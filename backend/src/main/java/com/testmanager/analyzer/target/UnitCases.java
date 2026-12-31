package com.testmanager.analyzer.target;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.testmanager.analyzer.exec.unit.UnitCase;

/**
 * Inputs to call a common function with (테스트기능고도화설계서 5.3): one ordinary call, then one value changed at a time to its
 * edges. Rules only; what the function answers is recorded by running it, and a person confirms that this is right.
 */
final class UnitCases {

    static final int MAX = 10;
    private static final Map<String, Object> SAMPLE = Map.of("$sample", true);
    private static final Pattern WORDS = Pattern.compile("(?i)^(message|msg|prefix|suffix|title|label|field|reason|memo|desc.*)$");
    private static final Pattern DATE = Pattern.compile("(?i).*(date|day|ymd)$|.*(De|Dt)$");
    private static final Pattern LITERAL = Pattern.compile("\"([A-Za-z][A-Za-z0-9_]*)\"");

    /** @param key part of the TC key; type NORMAL / BOUNDARY / EXCEPTION */
    record Draft(String key, String type, String name, UnitCase call) {
    }

    private UnitCases() {
    }

    /** @param code source of the method; @param mocks it is an instance method, so services may be behind it */
    static List<Draft> of(String classFqn, String method, List<UnitCase.Param> params, String code, boolean mocks) {
        String src = code == null ? "" : code;
        boolean dated = src.contains("[0-9]{4}-[0-9]{2}-[0-9]{2}") || src.contains("\\d{4}-\\d{2}-\\d{2}");
        boolean usesKey = params.stream().anyMatch(p -> raw(p).equals("Map")) && params.stream().anyMatch(p -> raw(p).equals("String") && p.name().equalsIgnoreCase("key"));
        UnitCase.Param limit = params.stream().filter(p -> number(p) && p.name().matches("(?i).*(limit|max|size|length|len).*")).findFirst().orElse(null);
        boolean bytes = src.contains("getBytes(");

        Set<String> keys = new LinkedHashSet<>();
        Matcher m = LITERAL.matcher(src);
        while (m.find() && keys.size() < 40) {
            if (m.group(1).contains("_") || !m.group(1).equals(m.group(1).toLowerCase())) {
                keys.add(m.group(1));
            }
        }
        Map<String, Object> base = new LinkedHashMap<>();
        for (UnitCase.Param p : params) {
            base.put(p.name(), usual(p, dated, usesKey, keys));
        }
        List<Draft> out = new ArrayList<>();
        Maker mk = new Maker(classFqn, method, params, List.copyOf(keys));
        out.add(mk.draft("NORMAL", "NORMAL", "일반 값", base, false));

        List<List<Draft>> perParam = new ArrayList<>();
        for (UnitCase.Param p : params) {
            List<Draft> v = new ArrayList<>();
            String n = p.name();
            String t = raw(p);
            if (t.equals("String") && (!WORDS.matcher(n).matches() || decides(src, n))) {
                boolean date = base.get(n).equals("2026-12-31");
                if (date) {
                    v.add(mk.with(base, n, "2026-02-30", "BAD_DATE", "EXCEPTION", "없는 날짜"));
                    v.add(mk.with(base, n, "20261231", "OTHER_FORM", "EXCEPTION", "다른 날짜 형식"));
                }
                if (limit != null && base.get(limit.name()) instanceof Number max) {
                    int k = max.intValue();
                    v.add(mk.with(base, n, "A".repeat(k), "AT_LIMIT", "BOUNDARY", "한도와 같은 길이"));
                    v.add(mk.with(base, n, "A".repeat(k + 1), "OVER_LIMIT", "BOUNDARY", "한도보다 1 긴 값"));
                    if (bytes) {
                        v.add(mk.with(base, n, "가".repeat(k / 3 + 1), "KOREAN", "BOUNDARY", "한글로 바이트 한도 초과"));
                    }
                }
                if (usesKey && n.equalsIgnoreCase("key")) {
                    v.add(mk.with(base, n, "TM_NO_KEY", "NO_KEY", "BOUNDARY", "없는 키"));
                } else {
                    v.add(mk.with(base, n, "", "EMPTY", "BOUNDARY", "빈 값"));
                    if (!date) {
                        v.add(mk.with(base, n, "TM_OTHER", "OTHER", "BOUNDARY", "다른 값"));
                    }
                }
                v.add(mk.with(base, n, null, "NULL", "EXCEPTION", "null"));
            } else if (t.equals("Map") && usesKey) {
                Map<String, Object> nul = new LinkedHashMap<>();
                nul.put("TM_KEY", null);
                v.add(mk.with(base, n, nul, "NULL_VALUE", "BOUNDARY", "값이 null"));
                v.add(mk.with(base, n, new LinkedHashMap<>(Map.of("TM_KEY", "TM문자")), "TEXT_VALUE", "BOUNDARY", "값이 숫자가 아닌 문자"));
                v.add(mk.with(base, n, new LinkedHashMap<>(Map.of("TM_KEY", "12")), "NUMBER_TEXT", "BOUNDARY", "값이 숫자로 된 문자"));
            } else if (number(p)) {
                if (p != limit) {
                    v.add(mk.with(base, n, 0, "ZERO", "BOUNDARY", "0"));
                    v.add(mk.with(base, n, -1, "NEGATIVE", "BOUNDARY", "음수"));
                }
            } else if (t.equalsIgnoreCase("boolean")) {
                v.add(mk.with(base, n, false, "FALSE", "BOUNDARY", "false"));
            } else if (list(t)) {
                v.add(mk.with(base, n, List.of(), "EMPTY", "BOUNDARY", "빈 목록"));
                if (p.type().contains("<String>") || p.type().equals("String[]")) {
                    v.add(mk.with(base, n, List.of("TM1", "TM1", "TM2"), "DUPLICATE", "BOUNDARY", "중복 값"));
                    v.add(mk.with(base, n, java.util.Arrays.asList("TM1", null), "NULL_ITEM", "EXCEPTION", "null이 든 목록"));
                }
                v.add(mk.with(base, n, null, "NULL", "EXCEPTION", "null"));
            }
            perParam.add(v);
        }
        if (mocks) {
            out.add(mk.draft("NO_DATA", "BOUNDARY", "의존 서비스가 빈 결과를 줌", base, true));
        }
        for (int i = 0; out.size() < MAX && perParam.stream().anyMatch(v -> !v.isEmpty()); i++) { // one per parameter in turn
            for (List<Draft> v : perParam) {
                if (!v.isEmpty() && out.size() < MAX) {
                    out.add(v.remove(0));
                }
            }
        }
        return out;
    }

    /** The source looks into the value (field.isEmpty(), fields.contains(field)) and does not just pass it on. */
    private static boolean decides(String src, String name) {
        return Pattern.compile("\\b" + name + "\\s*\\.\\s*\\w+\\(|(?:contains|equals|matches|containsKey)\\(\\s*" + name + "\\s*\\)").matcher(src).find();
    }

    private record Maker(String classFqn, String method, List<UnitCase.Param> params, List<String> keys) {

        Draft draft(String key, String type, String name, Map<String, Object> args, boolean empty) {
            return new Draft(key, type, name, new UnitCase("t", name, classFqn, method, params, args, empty, Map.of(), Map.of(), keys, List.of(), Map.of(), null));
        }

        Draft with(Map<String, Object> base, String param, Object value, String key, String type, String name) {
            Map<String, Object> a = new LinkedHashMap<>(base);
            a.put(param, value);
            return draft(key + ":" + param, type, param + "에 " + name, a, false);
        }
    }

    private static Object usual(UnitCase.Param p, boolean dated, boolean usesKey, Set<String> keys) {
        String t = raw(p);
        String n = p.name();
        if (t.equals("String")) {
            return usesKey && n.equalsIgnoreCase("key") ? "TM_KEY" : DATE.matcher(n).matches() || dated && !WORDS.matcher(n).matches() ? "2026-12-31"
                    : n.matches("(?i).*(direction|sortOrder)$") ? "ASC" : n.matches("(?i).*(yn|at)$") ? "Y" : "TM";
        }
        if (number(p)) {
            return n.matches("(?i).*(limit|max|size|length|len).*") ? 10 : 1;
        }
        if (t.equalsIgnoreCase("boolean")) {
            return true;
        }
        if (t.equals("Map") && usesKey) {
            return new LinkedHashMap<>(Map.of("TM_KEY", 7));
        }
        if (t.equals("Map") && !keys.isEmpty() && p.type().contains("<String")) {
            Map<String, Object> m = new LinkedHashMap<>();
            keys.forEach(k -> m.put(k, "TM_" + k));
            return m;
        }
        if (list(t) && (p.type().contains("<String>") || p.type().equals("String[]"))) {
            return List.of("TM1", "TM2");
        }
        if (t.equals("Supplier") && p.type().contains("Exception")) {
            return Map.of("$exception", "TM 오류");
        }
        return SAMPLE;
    }

    private static boolean list(String t) {
        return Set.of("List", "Collection", "Set", "Iterable").contains(t) || t.endsWith("[]");
    }

    private static boolean number(UnitCase.Param p) {
        return raw(p).matches("(?i)int|integer|long|short|bigdecimal|double|float");
    }

    private static String raw(UnitCase.Param p) {
        String t = p.type().replaceAll("<.*>", "").replace("...", "[]").replaceAll("\\s+", "");
        return t.substring(t.lastIndexOf('.') + 1);
    }
}
