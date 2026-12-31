package com.testmanager.analyzer.target;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.exec.unit.UnitCase;
import com.testmanager.analyzer.system.SysValues;

/**
 * Inputs for a method that hands something to another system (테스트기능고도화설계서 5.4). Which input makes it send is not written
 * anywhere, so it is found by trying: codes the source compares with are put in until something arrives at the mock server.
 * The place of the recipient, subject and body in the input is then known from what arrived.
 */
final class OutsideCases {

    static final int MAX = 20;
    static final Set<String> KINDS = Set.of("MAIL", "HTTP");
    private static final int TRIES = 24;
    private static final Pattern LITERAL = Pattern.compile("\"([A-Za-z][A-Za-z0-9_]*)\"");
    private static final Pattern PUT = Pattern.compile("\\.put\\(\\s*\"(\\w+)\"");
    private static final Pattern ADDRESS = Pattern.compile("(?i).*(mail|email|address|addr|recipient|receiver)$|^(to|from|cc|bcc)$");
    /** text(row, "KEY") or row.get("KEY") */
    private static final String READ = "[\\w.]+\\(\\s*(?:\\w+\\s*,\\s*)?\"(\\w+)\"\\s*\\)";
    private static final Pattern ASSIGNED = Pattern.compile("(\\w+)\\s*=\\s*(?:\\([\\w<>, ]+\\)\\s*)?" + READ);
    private static final Pattern VAR_EQ = Pattern.compile("(\\w+)\\.equals(?:IgnoreCase)?\\(\\s*\"([^\"]+)\"\\s*\\)");
    private static final Pattern EQ_VAR = Pattern.compile("\"([^\"]+)\"\\.equals(?:IgnoreCase)?\\(\\s*(\\w+)\\s*\\)");
    private static final Pattern EQ_READ = Pattern.compile("\"([^\"]+)\"\\.equals(?:IgnoreCase)?\\(\\s*" + READ + "\\s*\\)");
    private static final Pattern READ_EQ = Pattern.compile(READ + "\\.equals(?:IgnoreCase)?\\(\\s*\"([^\"]+)\"\\s*\\)");
    private static final Pattern CAUGHT = Pattern.compile("catch\\s*\\(\\s*(?:final\\s+)?((?:[a-z]\\w*\\.)*[A-Z]\\w*)");

    /** Runs cases without an expected result → id → its record (actual, args, flags, setupError). */
    interface Trial {
        Map<String, Map<String, Object>> run(List<UnitCase> cases);
    }

    private final String kind;
    private final String classFqn;
    private final String method;
    private final List<UnitCase.Param> params;
    private final List<String> keys;
    private final List<UnitCases.Draft> out = new ArrayList<>();

    private OutsideCases(String kind, String classFqn, String method, List<UnitCase.Param> params, List<String> keys) {
        this.kind = kind;
        this.classFqn = classFqn;
        this.method = method;
        this.params = params;
        this.keys = keys;
    }

    static List<UnitCases.Draft> of(String kind, String classFqn, String method, List<UnitCase.Param> params, String code, String wholeClass, Trial trial) {
        String src = code == null ? "" : code;
        Map<String, Set<String>> codes = codes(src, params);
        Set<String> skip = new LinkedHashSet<>();
        codes.values().forEach(skip::addAll);
        Matcher put = PUT.matcher(src);
        Set<String> written = new LinkedHashSet<>();
        while (put.find()) {
            written.add(put.group(1));
        }
        Set<String> keys = new LinkedHashSet<>(codes.keySet());
        Matcher m = LITERAL.matcher(src);
        while (m.find() && keys.size() < 40) {
            String k = m.group(1);
            boolean looksLikeCode = k.matches("[A-Z]+(?:_\\d+)+");
            if (!skip.contains(k) && !written.contains(k) && !looksLikeCode && (k.contains("_") || !k.equals(k.toLowerCase()))) {
                keys.add(k);
            }
        }
        params.forEach(p -> keys.remove(p.name()));
        OutsideCases o = new OutsideCases(kind, classFqn, method, params, List.copyOf(keys));
        return o.make(src, codes, caught(wholeClass == null ? src : wholeClass), trial);
    }

    /** Input key (or parameter) → texts the source compares its value with. */
    static Map<String, Set<String>> codes(String src, List<UnitCase.Param> params) {
        Map<String, String> holds = new LinkedHashMap<>(); // variable → key it was read from
        params.forEach(p -> holds.put(p.name(), p.name()));
        each(ASSIGNED, src, m -> holds.put(m.group(1), m.group(2)));
        Map<String, Set<String>> out = new LinkedHashMap<>();
        BiConsumer<String, String> add = (k, v) -> {
            if (k != null) {
                out.computeIfAbsent(k, x -> new LinkedHashSet<>()).add(v);
            }
        };
        each(VAR_EQ, src, m -> add.accept(holds.get(m.group(1)), m.group(2)));
        each(EQ_VAR, src, m -> add.accept(holds.get(m.group(2)), m.group(1)));
        each(EQ_READ, src, m -> add.accept(m.group(2), m.group(1)));
        each(READ_EQ, src, m -> add.accept(m.group(1), m.group(2)));
        return out;
    }

    /** Exceptions of libraries the class handles by itself: worth raising, for it says something special follows. */
    static List<String> caught(String source) {
        Set<String> out = new LinkedHashSet<>();
        each(CAUGHT, source, m -> {
            String t = m.group(1);
            if (t.contains(".")) {
                out.add(t);
            } else {
                each(Pattern.compile("import\\s+([\\w.]+\\." + t + ")\\s*;"), source, i -> out.add(i.group(1)));
            }
        });
        out.removeIf(t -> t.startsWith("java.") || t.startsWith("jakarta."));
        return List.copyOf(out);
    }

    private static void each(Pattern p, String s, java.util.function.Consumer<Matcher> c) {
        Matcher m = p.matcher(s);
        while (m.find()) {
            c.accept(m);
        }
    }

    private Map<String, Object> server(Object... more) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("kind", kind);
        m.put("mode", "MAIL".equals(kind) ? "ACCEPT" : "ANSWER");
        if ("HTTP".equals(kind)) {
            m.put("status", 200);
            m.put("body", "{}");
        }
        for (int i = 0; i < more.length; i += 2) {
            m.put((String) more[i], more[i + 1]);
        }
        return m;
    }

    private UnitCase call(String name, Map<String, Object> args, Map<String, Object> outside, Map<String, Object> stubs, Map<String, Object> self) {
        return new UnitCase("t", name, classFqn, method, params, args, false, stubs, self, keys, List.of(), outside, null);
    }

    private void add(String key, String type, String name, Map<String, Object> args, Map<String, Object> outside) {
        add(key, type, name, args, outside, Map.of(), Map.of());
    }

    private void add(String key, String type, String name, Map<String, Object> args, Map<String, Object> outside, Map<String, Object> stubs, Map<String, Object> self) {
        if (out.size() < MAX) {
            out.add(new UnitCases.Draft(key, type, name, call(name, args, outside, stubs, self)));
        }
    }

    private List<UnitCases.Draft> make(String src, Map<String, Set<String>> codes, List<String> caught, Trial trial) {
        Map<String, Object> sample = new LinkedHashMap<>();
        params.forEach(p -> sample.put(p.name(), Map.of("$sample", true)));
        Map<String, Object> first = trial.run(List.of(call("견본", sample, server(), Map.of(), Map.of()).as("p", null))).getOrDefault("p", Map.of());
        if (first.get("actual") == null) {
            throw SysValues.bad("시험 값으로 호출하지 못함: " + Texts.cut(String.valueOf(first.getOrDefault("setupError", first.getOrDefault("error", "실행 결과 없음"))), 500));
        }
        // written out in full, so that a person can read and change every value; what cannot be written stays a sample
        Map<String, Object> written = map(first.get("args"));
        List<UnitCase> each = new ArrayList<>();
        for (int i = 0; i < params.size(); i++) {
            Map<String, Object> a = new LinkedHashMap<>(sample);
            a.put(params.get(i).name(), written.get(params.get(i).name()));
            each.add(call("견본", a, server(), Map.of(), Map.of()).as("p" + i, null));
        }
        Map<String, Map<String, Object>> ok = each.isEmpty() ? Map.of() : trial.run(each);
        Map<String, Object> filled = new LinkedHashMap<>(sample);
        for (int i = 0; i < params.size(); i++) {
            String n = params.get(i).name();
            if (ok.getOrDefault("p" + i, Map.of()).get("actual") != null) {
                filled.put(n, fill(n, written.get(n)));
            }
        }

        // codes that lead to a delivery
        List<Map<String, String>> combos = combos(codes);
        List<UnitCase> tries = new ArrayList<>();
        for (int i = 0; i < combos.size(); i++) {
            tries.add(call("견본", with(filled, combos.get(i)), server(), Map.of(), Map.of()).as("c" + i, null));
        }
        Map<String, Map<String, Object>> got = trial.run(tries);
        int hit = -1;
        for (int i = 0; i < combos.size() && hit < 0; i++) {
            if (!sent(got.get("c" + i)).isEmpty()) {
                hit = i;
            }
        }
        if (hit < 0) {
            Map<String, Object> why = map(map(got.getOrDefault("c0", Map.of()).get("actual")).get("throws"));
            throw SysValues.bad("시험 값 " + combos.size() + "가지로 호출했지만 외부로 나간 것이 없음" + (why.isEmpty() ? "" : " (" + why.get("type") + ": " + Texts.cut(String.valueOf(why.get("message")), 300) + ")")
                    + ". 이 메서드의 발송 조건을 확인하세요");
        }
        Map<String, Object> base = with(filled, combos.get(hit));
        Map<String, Object> ran = got.get("c" + hit);
        Map<String, Object> arrived = map(sent(ran).get(0));

        add("NORMAL", "NORMAL", "정상 발송", base, server());
        if ("MAIL".equals(kind)) {
            mail(base, arrived);
        } else {
            http(base);
        }
        combos.get(hit).forEach((k, used) -> {
            List<String> others = new ArrayList<>(codes.get(k));
            others.remove(used);
            others.stream().limit(2).forEach(v -> add("CODE:" + k + ":" + v, "BOUNDARY", k + "가 " + v, with(base, Map.of(k, v)), server()));
            add("CODE:" + k + ":OTHER", "BOUNDARY", k + "가 소스에 없는 값", with(base, Map.of(k, "TM_OTHER")), server());
        });
        if (ran.get("flags") instanceof List<?> flags) {
            for (Object f : flags) {
                if (Pattern.compile("\\b" + Pattern.quote(f.toString()) + "\\b").matcher(src).find()) {
                    add("FLAG:" + f, "BOUNDARY", "설정 " + f + "가 false", base, server(), Map.of(), Map.of(f.toString(), false));
                }
            }
        }
        Set<String> services = new LinkedHashSet<>();
        if (map(ran.get("actual")).get("calls") instanceof List<?> l) {
            l.forEach(c -> services.add(String.valueOf(map(c).get("method"))));
        }
        services.stream().limit(2).forEach(s -> {
            add("SERVICE:" + s, "EXCEPTION", s + "에서 오류 발생", base, server(), Map.of(s, Map.of("$exception", "TM 오류")), Map.of());
            caught.stream().limit(2).forEach(type -> {
                String simple = type.substring(type.lastIndexOf('.') + 1);
                add("SERVICE:" + s + ":" + simple, "EXCEPTION", s + "에서 " + simple + " 발생", base, server(), Map.of(s, Map.of("$exception", "TM 오류", "type", type)), Map.of());
            });
        });
        return out;
    }

    private void mail(Map<String, Object> base, Map<String, Object> arrived) {
        List<Object> to = place(base, arrived.get("toEmail") instanceof List<?> l && !l.isEmpty() ? l.get(0) : null);
        List<Object> subject = place(base, arrived.get("subject"));
        List<Object> body = place(base, arrived.get("body"));
        add("REJECT_TO", "EXCEPTION", "메일 서버가 수신자를 거부", base, server("mode", "REJECT_TO"));
        add("REJECT_DATA", "EXCEPTION", "메일 서버가 내용을 거부", base, server("mode", "REJECT_DATA"));
        add("DOWN", "EXCEPTION", "메일 서버에 연결할 수 없음", base, server("mode", "DOWN"));
        if (to != null) {
            List<Object> rows = to.stream().anyMatch(Integer.class::isInstance) ? to.subList(0, lastIndex(to)) : null;
            if (rows != null) {
                // the same row for a second person; the server refuses the first one
                Map<String, Object> two = copy(base);
                List<Object> list = list(at(two, rows));
                Map<String, Object> again = copy(two);
                list.add(at(again, to.subList(0, rows.size() + 1)));
                List<Object> second = new ArrayList<>(to);
                second.set(rows.size(), list.size() - 1);
                put(two, second, "tm.second@example.com");
                add("ONE_REJECTED", "EXCEPTION", "두 명 중 첫 수신자만 거부", two, server("mode", "REJECT_TO", "rejectTo", at(base, to)));
                add("TWO", "NORMAL", "두 명에게 발송", two, server());
                Map<String, Object> none = copy(base);
                put(none, rows, new ArrayList<>());
                add("NOBODY", "BOUNDARY", "발송 대상 없음", none, server());
            }
            add("NO_TO", "EXCEPTION", "받는 주소가 빈 값", changed(base, to, ""), server());
            add("BAD_TO", "EXCEPTION", "받는 주소의 형식 오류", changed(base, to, "TM 주소 아님"), server());
        }
        if (subject != null) {
            add("SUBJECT_TEXT", "BOUNDARY", "제목에 한글과 특수 문자", changed(base, subject, "[TM] 한글 제목 & <특수> \"문자\" 100% 확인을 위해 한 줄을 넘기는 긴 제목입니다"), server());
            add("SUBJECT_LINES", "EXCEPTION", "제목에 줄바꿈과 메일 헤더 문구", changed(base, subject, "TM 제목\r\nBcc: tm.hidden@example.com"), server());
            add("NO_SUBJECT", "BOUNDARY", "제목이 빈 값", changed(base, subject, ""), server());
        }
        if (body != null) {
            add("BODY_TEXT", "BOUNDARY", "본문에 한글, HTML, 줄바꿈", changed(base, body, "<p>TM 한글 본문 &amp; <b>굵게</b></p>\n.\n둘째 줄"), server());
        }
    }

    private void http(Map<String, Object> base) {
        add("HTTP_500", "EXCEPTION", "상대 시스템이 오류(HTTP 500)를 응답", base, server("status", 500, "body", "{\"message\":\"TM 오류\"}"));
        add("HTTP_404", "EXCEPTION", "상대 시스템이 자료 없음(HTTP 404)을 응답", base, server("status", 404, "body", "{\"message\":\"TM 없음\"}"));
        add("EMPTY_BODY", "BOUNDARY", "응답 내용이 비어 있음", base, server("body", ""));
        add("BROKEN_BODY", "EXCEPTION", "응답이 JSON 형식이 아님", base, server("body", "TM 형식 오류"));
        add("SILENT", "EXCEPTION", "상대 시스템이 15초 동안 응답하지 않음", base, server("mode", "SILENT"));
        add("DOWN", "EXCEPTION", "상대 시스템에 연결할 수 없음", base, server("mode", "DOWN"));
    }

    // ------------------------------------------------------------ values

    private static List<Map<String, String>> combos(Map<String, Set<String>> codes) {
        List<Map<String, String>> all = new ArrayList<>(List.of(new LinkedHashMap<>()));
        for (Map.Entry<String, Set<String>> e : codes.entrySet()) {
            List<Map<String, String>> next = new ArrayList<>();
            for (Map<String, String> m : all) {
                for (String v : e.getValue()) {
                    Map<String, String> x = new LinkedHashMap<>(m);
                    x.put(e.getKey(), v);
                    next.add(x);
                }
            }
            all = next.size() > TRIES ? next.subList(0, TRIES) : next;
        }
        return all;
    }

    /** Sample texts become addresses where the name asks for one, and tell their name elsewhere. */
    private static Object fill(String name, Object v) {
        if (v instanceof Map<?, ?> m) {
            Map<String, Object> out = new LinkedHashMap<>();
            m.forEach((k, x) -> out.put(String.valueOf(k), fill(String.valueOf(k), x)));
            return out;
        }
        if (v instanceof List<?> l) {
            List<Object> out = new ArrayList<>();
            l.forEach(x -> out.add(fill(name, x)));
            return out;
        }
        return v instanceof String s && s.startsWith("TM") ? ADDRESS.matcher(name).matches() ? "tm." + name.toLowerCase() + "@example.com" : "TM_" + name : v;
    }

    private static Map<String, Object> with(Map<String, Object> tree, Map<String, String> values) {
        Map<String, Object> t = copy(tree);
        set(t, values);
        return t;
    }

    @SuppressWarnings("unchecked")
    private static void set(Object node, Map<String, String> values) {
        if (node instanceof Map<?, ?> m) {
            ((Map<String, Object>) m).replaceAll((k, v) -> values.containsKey(k) && !(v instanceof Map) && !(v instanceof List) ? values.get(k) : v);
            m.values().forEach(v -> set(v, values));
        } else if (node instanceof List<?> l) {
            l.forEach(v -> set(v, values));
        }
    }

    /** Where in the input a text that arrived came from; null: not from the input. */
    private static List<Object> place(Object tree, Object arrived) {
        if (!(arrived instanceof String s) || s.isBlank()) {
            return null;
        }
        List<Object> path = new ArrayList<>();
        return find(tree, s, path) ? path : null;
    }

    private static boolean find(Object node, String text, List<Object> path) {
        if (node instanceof String s) {
            return s.length() > 3 && (text.equals(s) || text.contains(s));
        }
        if (node instanceof Map<?, ?> m) {
            for (Map.Entry<?, ?> e : m.entrySet()) {
                path.add(e.getKey());
                if (find(e.getValue(), text, path)) {
                    return true;
                }
                path.remove(path.size() - 1);
            }
        } else if (node instanceof List<?> l) {
            for (int i = 0; i < l.size(); i++) {
                path.add(i);
                if (find(l.get(i), text, path)) {
                    return true;
                }
                path.remove(path.size() - 1);
            }
        }
        return false;
    }

    private static int lastIndex(List<Object> path) {
        int i = path.size() - 1;
        while (!(path.get(i) instanceof Integer)) {
            i--;
        }
        return i;
    }

    private static Object at(Object tree, List<Object> path) {
        Object o = tree;
        for (Object p : path) {
            o = p instanceof Integer i ? ((List<?>) o).get(i) : ((Map<?, ?>) o).get(p);
        }
        return o;
    }

    @SuppressWarnings("unchecked")
    private static void put(Map<String, Object> tree, List<Object> path, Object v) {
        Object o = at(tree, path.subList(0, path.size() - 1));
        Object last = path.get(path.size() - 1);
        if (last instanceof Integer i) {
            ((List<Object>) o).set(i, v);
        } else {
            ((Map<String, Object>) o).put((String) last, v);
        }
    }

    private static Map<String, Object> changed(Map<String, Object> tree, List<Object> path, Object v) {
        Map<String, Object> t = copy(tree);
        put(t, path, v);
        return t;
    }

    private static Map<String, Object> copy(Map<String, Object> tree) {
        return JsonUtil.toMap(JsonUtil.toJson(tree));
    }

    static List<?> sent(Map<String, Object> run) {
        return run != null && map(run.get("actual")).get("sent") instanceof List<?> l ? l : List.of();
    }

    @SuppressWarnings("unchecked")
    private static List<Object> list(Object o) {
        return (List<Object>) o;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object o) {
        return o instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }
}
