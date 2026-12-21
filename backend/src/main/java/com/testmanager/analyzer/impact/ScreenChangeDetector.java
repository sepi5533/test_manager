package com.testmanager.analyzer.impact;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.testmanager.analyzer.impact.ChangeDetector.Change;

/**
 * Screen changes between two RUNs (impact analysis phase 3, design 4.3): screens, routes, elements, the screens' API calls
 * and menus, compared by keys that do not depend on the RUN (screen key, element identity, event + HTTP method + URL, menu
 * ID). Pure: the caller loads both RUNs' screen facts.
 *
 * <p>Origin: SOURCE when one of the files the screen uses changed (or file hashes are unknown), else ANALYZER (the
 * analyzer or the linked backend RUN differs, the screen's sources do not).
 */
public final class ScreenChangeDetector {

    public record ScreenRow(long id, String keyHash, String key, String name, String file, String route, String contentHash) {
    }

    public record ElementRow(long id, long screenId, String type, String tag, String htmlId, String nameAttr, String testId,
                             String inputType, String label, String text, boolean required, Integer maxLength, String file, Integer line) {
    }

    /** A call of a screen. event: event type + handler; targetKey / targetName: the backend method it is linked to. */
    public record CallRow(long id, long screenId, String event, String httpMethod, String url, String matchStatus, String targetKey,
                          String targetName, String file, Integer line) {
    }

    public record MenuRow(String id, String name, String url, String useYn) {
    }

    /** Screen facts of a RUN. filesOfScreen: screen ID → the files it uses (empty for RUNs before phase 3). */
    public record FeSnapshot(List<ScreenRow> screens, List<ElementRow> elements, List<CallRow> calls, List<MenuRow> menus,
                             Map<Long, Set<String>> filesOfScreen) {
    }

    static final List<String> TYPE_ORDER = List.of("SCREEN", "ROUTE", "FE_CALL", "ELEMENT", "MENU");
    private static final String FE = "FRONTEND";

    private ScreenChangeDetector() {
    }

    /** changedFiles: paths of the changed files; null when the base RUN has no file hashes (everything counts as SOURCE). */
    public static List<Change> detect(FeSnapshot base, FeSnapshot cur, Set<String> changedFiles) {
        List<Change> out = new ArrayList<>();
        Map<String, ScreenRow> bs = new LinkedHashMap<>();
        base.screens().forEach(s -> bs.put(s.keyHash(), s));
        Map<String, ScreenRow> cs = new LinkedHashMap<>();
        cur.screens().forEach(s -> cs.put(s.keyHash(), s));
        Map<Long, List<ElementRow>> be = byScreen(base.elements(), ElementRow::screenId);
        Map<Long, List<ElementRow>> ce = byScreen(cur.elements(), ElementRow::screenId);
        Map<Long, List<CallRow>> bc = byScreen(base.calls(), CallRow::screenId);
        Map<Long, List<CallRow>> cc = byScreen(cur.calls(), CallRow::screenId);
        for (ScreenRow c : cs.values()) {
            ScreenRow b = bs.get(c.keyHash());
            String origin = origin(changedFiles, files(cur, c), b == null ? Set.of() : files(base, b));
            if (b == null) {
                out.add(screen(null, c, "ADDED", origin, "화면 추가"));
                continue;
            }
            if (!Objects.equals(b.contentHash(), c.contentHash()) && b.contentHash() != null && c.contentHash() != null) {
                out.add(screen(b, c, "MODIFIED", origin, "화면 파일이 바뀜"));
            }
            if (!Objects.equals(nz(b.route()), nz(c.route()))) {
                Map<String, Object> j = new LinkedHashMap<>();
                j.put("before", b.route());
                j.put("after", c.route());
                out.add(new Change(FE, "ROUTE", "MODIFIED", origin, c.name(), c.key(), c.id(), b.id(), c.file(), null, null,
                        "화면 주소 " + nz(b.route()) + " → " + nz(c.route()), j));
            }
            elements(c, be.getOrDefault(b.id(), List.of()), ce.getOrDefault(c.id(), List.of()), origin, out);
            calls(c, bc.getOrDefault(b.id(), List.of()), cc.getOrDefault(c.id(), List.of()), origin, out);
        }
        for (ScreenRow b : bs.values()) {
            if (!cs.containsKey(b.keyHash())) {
                out.add(screen(b, null, "REMOVED", origin(changedFiles, Set.of(), files(base, b)), "화면 삭제"));
            }
        }
        menus(base.menus(), cur.menus(), out);
        out.sort(Comparator.comparing((Change c) -> TYPE_ORDER.indexOf(c.objType())).thenComparing(c -> nz(c.objName()))
                .thenComparing(c -> nz(c.objKey())));
        return out;
    }

    // ------------------------------------------------------------------ elements

    /**
     * Element keys that survive line moves: type + the first identity it has (test id, id, name, label, text, tag), with a
     * sequence number among the screen's elements of the same identity (in source order).
     */
    public static Map<Long, String> stableKeys(List<ElementRow> elements) {
        List<ElementRow> sorted = new ArrayList<>(elements);
        sorted.sort(Comparator.comparing((ElementRow e) -> nz(e.file())).thenComparing(e -> e.line() == null ? 0 : e.line())
                .thenComparingLong(ElementRow::id));
        Map<String, Integer> seq = new HashMap<>();
        Map<Long, String> out = new LinkedHashMap<>();
        for (ElementRow e : sorted) {
            String ident = identity(e);
            int n = seq.merge(e.screenId() + "|" + ident, 1, Integer::sum);
            out.put(e.id(), n == 1 ? ident : ident + "#" + n);
        }
        return out;
    }

    private static String identity(ElementRow e) {
        String id = first(e.testId() == null ? null : "testid=" + e.testId(), e.htmlId() == null ? null : "id=" + e.htmlId(),
                e.nameAttr() == null ? null : "name=" + e.nameAttr(), e.label() == null ? null : "label=" + e.label(),
                e.text() == null ? null : "text=" + e.text(), "tag=" + nz(e.tag()));
        return nz(e.type()) + ":" + id;
    }

    /** What an element shows the user; null when it has nothing to show. */
    public static String elementName(ElementRow e) {
        // a form's text is all the text inside it: the first words are enough
        String n = first(e.label(), e.text(), e.nameAttr(), e.htmlId(), e.testId(), e.tag());
        if (n != null) {
            n = n.replaceAll("\\s+", " ");
        }
        return n != null && n.length() > 40 ? n.substring(0, 40) + "…" : n;
    }

    /** "GET /api/x"; an HTTP method the analyzer could not tell ({*}) is left out. */
    static String callText(String httpMethod, String url) {
        String m = httpMethod == null || httpMethod.contains("{*}") ? "" : httpMethod + " ";
        return (m + nz(url)).strip();
    }

    private static void elements(ScreenRow s, List<ElementRow> base, List<ElementRow> cur, String origin, List<Change> out) {
        Map<String, ElementRow> b = invert(base);
        Map<String, ElementRow> c = invert(cur);
        for (Map.Entry<String, ElementRow> e : c.entrySet()) {
            ElementRow a = b.get(e.getKey());
            ElementRow n = e.getValue();
            if (a == null) {
                out.add(element(s, e.getKey(), null, n, "ADDED", origin, "요소 추가"));
                continue;
            }
            List<String> diff = new ArrayList<>();
            diffOf(diff, "라벨", a.label(), n.label());
            diffOf(diff, "글자", a.text(), n.text());
            diffOf(diff, "입력 종류", a.inputType(), n.inputType());
            diffOf(diff, "필수", a.required() ? "Y" : "N", n.required() ? "Y" : "N");
            diffOf(diff, "최대 길이", a.maxLength() == null ? null : String.valueOf(a.maxLength()),
                    n.maxLength() == null ? null : String.valueOf(n.maxLength()));
            if (!diff.isEmpty()) {
                out.add(element(s, e.getKey(), a, n, "MODIFIED", origin, String.join(", ", diff)));
            }
        }
        for (Map.Entry<String, ElementRow> e : b.entrySet()) {
            if (!c.containsKey(e.getKey())) {
                out.add(element(s, e.getKey(), e.getValue(), null, "REMOVED", origin, "요소 삭제"));
            }
        }
    }

    private static Map<String, ElementRow> invert(List<ElementRow> rows) {
        Map<Long, String> keys = stableKeys(rows);
        Map<Long, ElementRow> byId = new HashMap<>();
        rows.forEach(r -> byId.put(r.id(), r));
        Map<String, ElementRow> out = new LinkedHashMap<>();
        keys.forEach((id, k) -> out.put(k, byId.get(id)));
        return out;
    }

    private static Change element(ScreenRow s, String key, ElementRow a, ElementRow b, String type, String origin, String detail) {
        ElementRow e = b != null ? b : a;
        Map<String, Object> j = new LinkedHashMap<>();
        j.put("screenId", s.id());
        j.put("elementType", e.type());
        return new Change(FE, "ELEMENT", type, origin, nz(s.name()) + " › " + nz(elementName(e)), s.key() + "|" + key,
                b == null ? null : b.id(), a == null ? null : a.id(), e.file(), e.line(), e.line(), detail, j);
    }

    // ------------------------------------------------------------------ calls

    private static void calls(ScreenRow s, List<CallRow> base, List<CallRow> cur, String origin, List<Change> out) {
        Map<String, CallRow> b = callKeys(base);
        Map<String, CallRow> c = callKeys(cur);
        for (Map.Entry<String, CallRow> e : c.entrySet()) {
            CallRow a = b.get(e.getKey());
            CallRow n = e.getValue();
            if (a == null) {
                out.add(call(s, e.getKey(), null, n, "ADDED", origin, "화면 호출 추가"
                        + ("MATCHED".equals(n.matchStatus()) ? "" : " (맞는 API 없음: " + n.matchStatus() + ")")));
            } else if (!Objects.equals(a.matchStatus(), n.matchStatus()) || !Objects.equals(a.targetKey(), n.targetKey())) {
                String d = !Objects.equals(a.matchStatus(), n.matchStatus())
                        ? "API 연결 " + a.matchStatus() + " → " + n.matchStatus()
                        : "연결 API " + nz(a.targetName()) + " → " + nz(n.targetName());
                out.add(call(s, e.getKey(), a, n, "MODIFIED", origin, d));
            }
        }
        for (Map.Entry<String, CallRow> e : b.entrySet()) {
            if (!c.containsKey(e.getKey())) {
                out.add(call(s, e.getKey(), e.getValue(), null, "REMOVED", origin, "화면 호출 삭제"));
            }
        }
    }

    /** Call key: event | HTTP method URL, with a sequence number for the same call made twice. */
    static Map<String, CallRow> callKeys(List<CallRow> rows) {
        List<CallRow> sorted = new ArrayList<>(rows);
        sorted.sort(Comparator.comparing((CallRow c) -> nz(c.file())).thenComparing(c -> c.line() == null ? 0 : c.line())
                .thenComparingLong(CallRow::id));
        Map<String, CallRow> out = new LinkedHashMap<>();
        for (CallRow c : sorted) {
            String k = nz(c.event()) + "|" + nz(c.httpMethod()) + " " + nz(c.url());
            String key = k;
            for (int n = 2; out.containsKey(key); n++) {
                key = k + "#" + n;
            }
            out.put(key, c);
        }
        return out;
    }

    private static Change call(ScreenRow s, String key, CallRow a, CallRow b, String type, String origin, String detail) {
        CallRow c = b != null ? b : a;
        Map<String, Object> j = new LinkedHashMap<>();
        j.put("screenId", s.id());
        j.put("event", c.event());
        j.put("httpMethod", c.httpMethod());
        j.put("url", c.url());
        j.put("matchBefore", a == null ? null : a.matchStatus());
        j.put("matchAfter", b == null ? null : b.matchStatus());
        j.put("targetBefore", a == null ? null : a.targetKey());
        j.put("targetAfter", b == null ? null : b.targetKey());
        j.put("targetName", c.targetName());
        j.put("line", c.line());
        return new Change(FE, "FE_CALL", type, origin, nz(s.name()) + " › " + callText(c.httpMethod(), c.url()),
                s.key() + "|" + key, b == null ? null : b.id(), a == null ? null : a.id(), c.file(), c.line(), c.line(), detail, j);
    }

    // ------------------------------------------------------------------ menus, screens

    private static void menus(List<MenuRow> base, List<MenuRow> cur, List<Change> out) {
        Map<String, MenuRow> b = new LinkedHashMap<>();
        base.forEach(m -> b.put(m.id(), m));
        Map<String, MenuRow> c = new LinkedHashMap<>();
        cur.forEach(m -> c.put(m.id(), m));
        for (MenuRow m : c.values()) {
            MenuRow a = b.get(m.id());
            if (a == null) {
                out.add(menu(m, "ADDED", "메뉴 추가"));
                continue;
            }
            List<String> diff = new ArrayList<>();
            diffOf(diff, "이름", a.name(), m.name());
            diffOf(diff, "주소", a.url(), m.url());
            diffOf(diff, "사용", a.useYn(), m.useYn());
            if (!diff.isEmpty()) {
                out.add(menu(m, "MODIFIED", String.join(", ", diff)));
            }
        }
        for (MenuRow a : b.values()) {
            if (!c.containsKey(a.id())) {
                out.add(menu(a, "REMOVED", "메뉴 삭제"));
            }
        }
    }

    private static Change menu(MenuRow m, String type, String detail) {
        // menus come from the menu source (DB, file); a change there is a real change even with the same screen sources
        return new Change(FE, "MENU", type, "SOURCE", m.name(), m.id(), null, null, null, null, null, detail, null);
    }

    private static Change screen(ScreenRow b, ScreenRow c, String type, String origin, String detail) {
        ScreenRow s = c != null ? c : b;
        return new Change(FE, "SCREEN", type, origin, s.name(), s.key(), c == null ? null : c.id(), b == null ? null : b.id(), s.file(),
                null, null, detail + (s.route() == null ? "" : " (" + s.route() + ")"), null);
    }

    private static Set<String> files(FeSnapshot snap, ScreenRow s) {
        Set<String> f = snap.filesOfScreen().get(s.id());
        return f != null && !f.isEmpty() ? f : s.file() == null ? Set.of() : Set.of(s.file());
    }

    private static String origin(Set<String> changedFiles, Set<String> a, Set<String> b) {
        if (changedFiles == null) {
            return "SOURCE";
        }
        for (String f : a) {
            if (changedFiles.contains(f)) {
                return "SOURCE";
            }
        }
        for (String f : b) {
            if (changedFiles.contains(f)) {
                return "SOURCE";
            }
        }
        return "ANALYZER";
    }

    // ------------------------------------------------------------------ helpers

    private static <T> Map<Long, List<T>> byScreen(List<T> rows, java.util.function.ToLongFunction<T> screen) {
        Map<Long, List<T>> out = new HashMap<>();
        for (T r : rows) {
            out.computeIfAbsent(screen.applyAsLong(r), k -> new ArrayList<>()).add(r);
        }
        return out;
    }

    private static void diffOf(List<String> out, String what, String a, String b) {
        if (!Objects.equals(blank(a), blank(b))) {
            out.add(what + " " + nzDash(a) + " → " + nzDash(b));
        }
    }

    private static String first(String... v) {
        for (String s : v) {
            if (s != null && !s.isBlank()) {
                return s.strip();
            }
        }
        return null;
    }

    private static String blank(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }

    private static String nzDash(String s) {
        return blank(s) == null ? "-" : s.strip();
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
