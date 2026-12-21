package com.testmanager.analyzer.frontend.link;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Screen link of backend endpoints: does a screen really call the URL? The frontend sources (JSP, JS, HTML) are read
 * as text; a URL literal counts as <b>LINKED</b> when it sits in markup or top-level script (a button's
 * {@code href="javascript:goDelete('/a/delete.do')"}, an event binding) or in a named JS function that such code
 * reaches through calls, <b>DEFINED_ONLY</b> when it sits only in functions nothing reachable calls (cpms
 * {@code fn_ajaxDelete()} in RestdeView.jsp), and an endpoint no screen mentions is <b>UNLINKED</b>. The entry URL
 * of a menu is LINKED. Functions defined in a JSP are visible in that JSP; functions of .js files and of included
 * JSP fragments are global. Ajax or not does not matter: {@code goAjaxSubmit('/cosy/menu/ajaxDelete.do')} behind the
 * delete button of the menu screen is LINKED. An UNLINKED endpoint the server itself calls (Spring
 * configuration URL, Java redirect or forward) is <b>SERVER_ONLY</b> ({@link #withServerCalls}).
 */
public final class ScreenLinkAnalyzer {

    public static final String LINKED = "LINKED";
    public static final String DEFINED_ONLY = "DEFINED_ONLY";
    public static final String UNLINKED = "UNLINKED";
    /** No screen mentions it, but the server calls it: a configuration URL or a Java redirect/forward. */
    public static final String SERVER_ONLY = "SERVER_ONLY";

    static final Set<String> EXT = Set.of("jsp", "jspf", "js", "html", "htm", "tag", "vm", "ftl");
    private static final Set<String> SKIP_DIRS = Set.of("node_modules", ".git", ".svn", "target", "build", "dist", "classes");
    private static final long MAX_FILE = 2L * 1024 * 1024;
    private static final int MAX_EVIDENCE = 10;

    /** "/a/b/c.do", '/a/b.do?x=1', ${ctx}/a/b.do: absolute literal paths ending in a short extension. */
    private static final Pattern ABS = Pattern.compile("(?<![\\w.])(/[A-Za-z0-9_\\-]+(?:/[A-Za-z0-9_\\-.]+)*\\.[A-Za-z]{2,6})(?=[\"'?#;\\s)&<]|$)");
    /** 'name.do': a relative call, resolved against the folder of the screen. */
    private static final Pattern REL = Pattern.compile("[\"']([A-Za-z][A-Za-z0-9_\\-]*\\.(?:do|action|json))[\"'?]");
    private static final Pattern DEF_FUNCTION = Pattern.compile("\\bfunction\\s+([A-Za-z_$][\\w$]*)\\s*\\(");
    private static final Pattern DEF_ASSIGN = Pattern.compile("([A-Za-z_$][\\w$]*)\\s*=\\s*function\\b\\s*[\\w$]*\\s*\\(");
    private static final Pattern DEF_ARROW = Pattern.compile("([A-Za-z_$][\\w$]*)\\s*=\\s*(?:async\\s*)?\\([^()]*\\)\\s*=>\\s*\\{");
    private static final Pattern IDENT = Pattern.compile("[A-Za-z_$][\\w$]*");
    private static final Pattern SCRIPT = Pattern.compile("(?is)<script\\b[^>]*>(.*?)</script\\s*>");
    private static final Pattern INCLUDE = Pattern.compile("(?i)(?:<%@\\s*include\\s+file|<jsp:include\\s+page|<c:import\\s+url)\\s*=\\s*[\"']([^\"']+)[\"']");
    private static final Pattern MSG_CODE = Pattern.compile("(?i)<spring:message\\s+code\\s*=\\s*[\"']([^\"']+)[\"']");
    private static final Pattern ATTR_TEXT = Pattern.compile("(?i)\\b(?:value|title|alt)\\s*=\\s*[\"']([^\"']+)[\"']");
    private static final Pattern LABEL_TEXT = Pattern.compile("[\\p{L}\\p{N}]");
    private static final Set<String> KEYWORDS = Set.of("function", "var", "let", "const", "return", "if", "else", "for", "while", "new",
            "this", "true", "false", "null", "typeof", "window", "document");

    /** A backend endpoint: entry method and its URL (several URLs separated by commas). */
    public record Endpoint(long methodId, String urlPath) {
    }

    /** Where a screen refers to an endpoint. chain: the JS functions from the trigger to the URL. */
    public record Evidence(String file, int line, String status, String function, String trigger, String chain) {
    }

    public record Link(long methodId, String urlPath, String status, int linkedRefs, int definedRefs, String trigger,
                       String screenFile, List<Evidence> evidence) {
    }

    /**
     * A call a parsed screen makes, already matched to an endpoint (React: TB_FE_API_CALL MATCHED). The text scan
     * above only knows JSP/JS literals ending in .do; a React screen calls /api/v1/... from .tsx through api modules.
     */
    public record ScreenCall(long methodId, String screenFile, String callFile, int line, String trigger) {
    }

    private ScreenLinkAnalyzer() {
    }

    /** Endpoints a parsed screen calls become LINKED, with the screen call as first evidence. */
    public static List<Link> withScreenCalls(List<Link> links, List<ScreenCall> calls) {
        Map<Long, List<ScreenCall>> byMethod = new LinkedHashMap<>();
        for (ScreenCall c : calls) {
            byMethod.computeIfAbsent(c.methodId(), k -> new ArrayList<>()).add(c);
        }
        List<Link> out = new ArrayList<>(links.size());
        for (Link l : links) {
            List<ScreenCall> cs = byMethod.get(l.methodId());
            if (cs == null || cs.isEmpty()) {
                out.add(l);
                continue;
            }
            List<Evidence> ev = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            for (ScreenCall c : cs) {
                if (seen.add(c.callFile() + ":" + c.line() + ":" + c.screenFile())) {
                    ev.add(new Evidence(c.callFile(), c.line(), LINKED, null, c.trigger(), null));
                }
            }
            int screenRefs = ev.size();
            ev.addAll(l.evidence());
            boolean wasLinked = LINKED.equals(l.status());
            out.add(new Link(l.methodId(), l.urlPath(), LINKED, l.linkedRefs() + screenRefs, l.definedRefs(),
                    wasLinked ? l.trigger() : cut(cs.get(0).trigger(), 500),
                    wasLinked && l.screenFile() != null ? l.screenFile() : cs.get(0).screenFile(),
                    List.copyOf(ev.subList(0, Math.min(MAX_EVIDENCE, ev.size())))));
        }
        return out;
    }

    /**
     * UNLINKED endpoints the server itself calls (configuration URL, Java redirect or forward,
     * {@link ServerCallScanner}) become SERVER_ONLY, with those references as evidence. A method redirecting to its
     * own URL does not count.
     */
    public static List<Link> withServerCalls(List<Link> links, List<Endpoint> endpoints, List<ServerCallScanner.ServerRef> refs) {
        UrlIndex idx = new UrlIndex(endpoints);
        Map<Long, List<ServerCallScanner.ServerRef>> byMethod = new LinkedHashMap<>();
        for (ServerCallScanner.ServerRef r : refs) {
            for (Endpoint ep : idx.absolute(r.url())) {
                if (r.fromMethodId() == null || r.fromMethodId() != ep.methodId()) {
                    byMethod.computeIfAbsent(ep.methodId(), k -> new ArrayList<>()).add(r);
                }
            }
        }
        List<Link> out = new ArrayList<>(links.size());
        for (Link l : links) {
            List<ServerCallScanner.ServerRef> rs = byMethod.get(l.methodId());
            if (!UNLINKED.equals(l.status()) || rs == null || rs.isEmpty()) {
                out.add(l);
                continue;
            }
            List<Evidence> ev = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            for (ServerCallScanner.ServerRef r : rs) {
                if (seen.add(r.file() + ":" + r.line() + ":" + r.trigger()) && ev.size() < MAX_EVIDENCE) {
                    ev.add(new Evidence(r.file(), r.line(), SERVER_ONLY, null, r.trigger(), null));
                }
            }
            out.add(new Link(l.methodId(), l.urlPath(), SERVER_ONLY, l.linkedRefs(), l.definedRefs(),
                    cut("서버 호출: " + rs.get(0).trigger() + (seen.size() > 1 ? " 외 " + (seen.size() - 1) + "곳" : ""), 500),
                    null, List.copyOf(ev)));
        }
        return out;
    }

    // ------------------------------------------------------------ entry points

    /** Reads the frontend sources under root (null or missing: no screen refers to anything). */
    public static List<Link> analyze(Path root, List<Endpoint> endpoints, Map<String, String> menuUrls) throws IOException {
        Map<String, String> files = new TreeMap<>();
        if (root != null && Files.isDirectory(root)) {
            try (Stream<Path> walk = Files.walk(root)) {
                walk.filter(p -> Files.isRegularFile(p) && EXT.contains(ext(p.getFileName().toString())) && !skipped(root, p))
                        .forEach(p -> {
                            String text = read(p);
                            if (text != null) {
                                files.put(root.relativize(p).toString().replace('\\', '/'), text);
                            }
                        });
            }
        }
        return analyze(files, endpoints, menuUrls);
    }

    /**
     * @param files    relative path (with '/') to text
     * @param menuUrls normalized menu entry URL to menu path
     */
    public static List<Link> analyze(Map<String, String> files, List<Endpoint> endpoints, Map<String, String> menuUrls) {
        List<Unit> units = new ArrayList<>();
        for (Map.Entry<String, String> e : files.entrySet()) {
            units.add(Unit.of(e.getKey(), e.getValue()));
        }
        Graph g = new Graph(units);
        g.reach();
        Map<Long, Acc> acc = new LinkedHashMap<>();
        for (Endpoint ep : endpoints) {
            acc.putIfAbsent(ep.methodId(), new Acc(ep));
        }
        UrlIndex idx = new UrlIndex(endpoints);
        for (int fi = 0; fi < units.size(); fi++) {
            Unit u = units.get(fi);
            Matcher m = ABS.matcher(u.code);
            while (m.find()) {
                for (Endpoint ep : idx.absolute(m.group(1))) {
                    acc.get(ep.methodId()).add(g.evidence(fi, m.start(1)));
                }
            }
            Matcher r = REL.matcher(u.code);
            while (r.find()) {
                for (Endpoint ep : idx.relative(r.group(1), u.dir)) {
                    acc.get(ep.methodId()).add(g.evidence(fi, r.start(1)));
                }
            }
        }
        if (menuUrls != null) {
            for (Map.Entry<String, String> mu : menuUrls.entrySet()) {
                for (Endpoint ep : idx.absolute(mu.getKey())) {
                    acc.get(ep.methodId()).menu(mu.getValue());
                }
            }
        }
        List<Link> out = new ArrayList<>();
        acc.values().forEach(a -> out.add(a.link()));
        return out;
    }

    // ------------------------------------------------------------ per endpoint

    private static final class Acc {
        final Endpoint ep;
        final List<Evidence> ev = new ArrayList<>();
        final Set<String> seen = new HashSet<>();
        int linked;
        int defined;

        Acc(Endpoint ep) {
            this.ep = ep;
        }

        void add(Evidence e) {
            if (!seen.add(e.file() + ":" + e.line() + ":" + e.status())) {
                return;
            }
            if (LINKED.equals(e.status())) {
                linked++;
            } else {
                defined++;
            }
            ev.add(e);
        }

        void menu(String path) {
            add(new Evidence(null, 0, LINKED, null, "메뉴: " + (path == null ? "-" : path), null));
        }

        Link link() {
            ev.sort(Comparator.comparing((Evidence e) -> LINKED.equals(e.status()) ? 0 : 1)
                    .thenComparing(e -> e.file() == null ? 0 : 1));
            String status = linked > 0 ? LINKED : defined > 0 ? DEFINED_ONLY : UNLINKED;
            Evidence first = ev.isEmpty() ? null : ev.get(0);
            String trigger = null;
            if (first != null && LINKED.equals(status)) {
                trigger = first.chain() != null ? first.chain() : first.trigger();
            } else if (first != null) {
                trigger = first.function() + "() 안에만 있음 — 호출하는 곳 없음";
            }
            return new Link(ep.methodId(), ep.urlPath(), status, linked, defined, cut(trigger, 500),
                    first == null ? null : first.file(), List.copyOf(ev.subList(0, Math.min(MAX_EVIDENCE, ev.size()))));
        }
    }

    // ------------------------------------------------------------ URL index

    private static final class UrlIndex {
        final Map<String, List<Endpoint>> exact = new HashMap<>();
        final Map<String, List<Endpoint>> lower = new HashMap<>();
        /** file name to (endpoint, module path lower-case) */
        final Map<String, List<Object[]>> byName = new HashMap<>();

        UrlIndex(List<Endpoint> endpoints) {
            for (Endpoint ep : endpoints) {
                if (ep.urlPath() == null) {
                    continue;
                }
                for (String part : ep.urlPath().split(",")) {
                    String u = part.strip();
                    if (u.isEmpty()) {
                        continue;
                    }
                    if (!u.startsWith("/")) {
                        u = "/" + u;
                    }
                    exact.computeIfAbsent(u, k -> new ArrayList<>()).add(ep);
                    lower.computeIfAbsent(u.toLowerCase(Locale.ROOT), k -> new ArrayList<>()).add(ep);
                    int slash = u.lastIndexOf('/');
                    String module = slash > 0 ? u.substring(0, slash).toLowerCase(Locale.ROOT) : "";
                    if (!module.isEmpty()) {
                        byName.computeIfAbsent(u.substring(slash + 1), k -> new ArrayList<>()).add(new Object[] {ep, module});
                    }
                }
            }
        }

        List<Endpoint> absolute(String url) {
            if (url == null) {
                return List.of();
            }
            List<Endpoint> hit = exact.get(url);
            if (hit == null) {
                hit = lower.get(url.toLowerCase(Locale.ROOT));
            }
            if (hit == null) { // context path in front: /ctx/a/b.do
                int second = url.indexOf('/', 1);
                if (second > 0) {
                    String rest = url.substring(second);
                    hit = exact.getOrDefault(rest, lower.get(rest.toLowerCase(Locale.ROOT)));
                }
            }
            return hit == null ? List.of() : hit;
        }

        List<Endpoint> relative(String name, String dir) {
            List<Object[]> c = byName.get(name);
            if (c == null || dir == null) {
                return List.of();
            }
            List<Endpoint> out = new ArrayList<>();
            for (Object[] x : c) {
                String module = (String) x[1];
                if (dir.contains(module + "/") || dir.endsWith(module)) {
                    out.add((Endpoint) x[0]);
                }
            }
            return out;
        }
    }

    // ------------------------------------------------------------ one source file

    private record Fn(int file, String name, int namePos, int bodyStart, int bodyEnd) {
    }

    private static final class Unit {
        final String path;
        final String dir;
        final String name;
        final boolean script;
        final String code;
        final int[] lines;
        final List<int[]> scriptRanges = new ArrayList<>();
        final List<Fn> fns = new ArrayList<>();
        final Set<String> includes = new HashSet<>();

        private Unit(String path, String code, boolean script) {
            this.path = path;
            int slash = path.lastIndexOf('/');
            this.dir = ("/" + (slash < 0 ? "" : path.substring(0, slash))).toLowerCase(Locale.ROOT);
            this.name = slash < 0 ? path : path.substring(slash + 1);
            this.script = script;
            this.code = code;
            List<Integer> ls = new ArrayList<>();
            ls.add(0);
            for (int i = 0; i < code.length(); i++) {
                if (code.charAt(i) == '\n') {
                    ls.add(i + 1);
                }
            }
            this.lines = ls.stream().mapToInt(Integer::intValue).toArray();
        }

        static Unit of(String path, String text) {
            boolean js = "js".equals(ext(path));
            char[] c = text.toCharArray();
            List<int[]> scripts = new ArrayList<>();
            if (js) {
                blankJs(c, 0, c.length);
            } else {
                blankBetween(c, "<%--", "--%>");
                Matcher m = SCRIPT.matcher(text);
                while (m.find()) {
                    scripts.add(new int[] {m.start(1), m.end(1)});
                }
                for (int[] s : scripts) {
                    blankJs(c, s[0], s[1]);
                }
                blankHtmlComments(c, scripts);
            }
            Unit u = new Unit(path, new String(c), js);
            u.scriptRanges.addAll(scripts);
            u.findFunctions();
            Matcher inc = INCLUDE.matcher(u.code);
            while (inc.find()) {
                String p = inc.group(1);
                int q = p.indexOf('?');
                p = q >= 0 ? p.substring(0, q) : p;
                u.includes.add(p.substring(p.lastIndexOf('/') + 1));
            }
            return u;
        }

        boolean minified() {
            return name.endsWith(".min.js");
        }

        int line(int pos) {
            int i = Arrays.binarySearch(lines, pos);
            return (i >= 0 ? i : -i - 2) + 1;
        }

        boolean inScript(int pos) {
            if (script) {
                return true;
            }
            for (int[] s : scriptRanges) {
                if (pos >= s[0] && pos < s[1]) {
                    return true;
                }
            }
            return false;
        }

        private void findFunctions() {
            for (Pattern p : List.of(DEF_FUNCTION, DEF_ASSIGN)) {
                Matcher m = p.matcher(code);
                while (m.find()) {
                    int open = m.end() - 1; // the '('
                    int close = match(code, open, '(', ')');
                    if (close < 0) {
                        continue;
                    }
                    int brace = skipSpace(code, close + 1);
                    if (brace < code.length() && code.charAt(brace) == '{') {
                        add(m.group(1), m.start(1), brace);
                    }
                }
            }
            Matcher a = DEF_ARROW.matcher(code);
            while (a.find()) {
                add(a.group(1), a.start(1), a.end() - 1);
            }
        }

        private void add(String fname, int namePos, int brace) {
            int end = match(code, brace, '{', '}');
            if (end < 0) {
                end = code.length();
            }
            for (Fn f : fns) {
                if (f.namePos() == namePos) {
                    return;
                }
            }
            fns.add(new Fn(-1, fname, namePos, brace, end));
        }

        /** Innermost function whose body holds pos, or -1 (markup or top-level script). */
        int context(int pos) {
            int best = -1;
            int bestStart = -1;
            for (int i = 0; i < fns.size(); i++) {
                Fn f = fns.get(i);
                if (pos > f.bodyStart() && pos < f.bodyEnd() && f.bodyStart() > bestStart) {
                    best = i;
                    bestStart = f.bodyStart();
                }
            }
            return best;
        }
    }

    // ------------------------------------------------------------ call graph over all files

    private record Edge(int fromFile, int pos, int to) {
    }

    private static final class Graph {
        final List<Unit> units;
        final List<Fn> fns = new ArrayList<>();
        /** per file: local function index (in fns) by name */
        final List<Map<String, List<Integer>>> local = new ArrayList<>();
        final Map<String, List<Integer>> global = new HashMap<>();
        final Map<Integer, List<Edge>> out = new HashMap<>();
        final List<Edge> roots = new ArrayList<>();
        final Map<Integer, Edge> via = new HashMap<>();
        /** per file: offset of its functions in fns */
        final int[] base;

        Graph(List<Unit> units) {
            this.units = units;
            this.base = new int[units.size()];
            Set<String> included = new HashSet<>();
            units.forEach(u -> included.addAll(u.includes));
            for (int fi = 0; fi < units.size(); fi++) {
                Unit u = units.get(fi);
                base[fi] = fns.size();
                Map<String, List<Integer>> loc = new HashMap<>();
                boolean shared = u.script && !u.minified() || !u.script && included.contains(u.name);
                for (Fn f : u.fns) {
                    int id = fns.size();
                    fns.add(new Fn(fi, f.name(), f.namePos(), f.bodyStart(), f.bodyEnd()));
                    loc.computeIfAbsent(f.name(), k -> new ArrayList<>()).add(id);
                    if (shared && f.name().length() > 2) {
                        global.computeIfAbsent(f.name(), k -> new ArrayList<>()).add(id);
                    }
                }
                local.add(loc);
            }
            for (int fi = 0; fi < units.size(); fi++) {
                Unit u = units.get(fi);
                if (u.minified()) {
                    continue;
                }
                Set<Integer> defPos = new HashSet<>();
                u.fns.forEach(f -> defPos.add(f.namePos()));
                Map<String, List<Integer>> loc = local.get(fi);
                Matcher m = IDENT.matcher(u.code);
                while (m.find()) {
                    String id = m.group();
                    if (defPos.contains(m.start()) || KEYWORDS.contains(id)) {
                        continue;
                    }
                    List<Integer> targets = loc.get(id);
                    if (targets == null) {
                        targets = global.get(id);
                    }
                    if (targets == null) {
                        continue;
                    }
                    int ctx = u.context(m.start());
                    for (int t : targets) {
                        Edge e = new Edge(fi, m.start(), t);
                        if (ctx < 0) {
                            roots.add(e);
                        } else {
                            out.computeIfAbsent(base[fi] + ctx, k -> new ArrayList<>()).add(e);
                        }
                    }
                }
            }
        }

        void reach() {
            Deque<Integer> q = new ArrayDeque<>();
            for (Edge e : roots) {
                if (!via.containsKey(e.to())) {
                    via.put(e.to(), e);
                    q.add(e.to());
                }
            }
            while (!q.isEmpty()) {
                int n = q.poll();
                for (Edge e : out.getOrDefault(n, List.of())) {
                    if (!via.containsKey(e.to())) {
                        via.put(e.to(), e);
                        q.add(e.to());
                    }
                }
            }
        }

        Evidence evidence(int fi, int pos) {
            Unit u = units.get(fi);
            int ctx = u.context(pos);
            if (ctx < 0) {
                return new Evidence(u.path, u.line(pos), LINKED, null, trigger(fi, pos), null);
            }
            int node = base[fi] + ctx;
            Fn fn = fns.get(node);
            if (!via.containsKey(node)) {
                return new Evidence(u.path, u.line(pos), DEFINED_ONLY, fn.name(), null, null);
            }
            List<String> names = new ArrayList<>();
            names.add(fn.name() + "()");
            Edge e = via.get(node);
            Set<Integer> guard = new HashSet<>();
            guard.add(node);
            while (true) {
                Unit eu = units.get(e.fromFile());
                int from = eu.context(e.pos());
                if (from < 0) {
                    String trig = trigger(e.fromFile(), e.pos());
                    StringBuilder chain = new StringBuilder(trig);
                    for (int i = names.size() - 1; i >= 0; i--) {
                        chain.append(" → ").append(names.get(i));
                    }
                    return new Evidence(u.path, u.line(pos), LINKED, fn.name(), trig, chain.toString());
                }
                int fromNode = base[e.fromFile()] + from;
                if (!guard.add(fromNode) || !via.containsKey(fromNode)) {
                    return new Evidence(u.path, u.line(pos), LINKED, fn.name(), null, String.join(" ← ", names));
                }
                names.add(fns.get(fromNode).name() + "()");
                e = via.get(fromNode);
            }
        }

        /** What starts the call at a markup or top-level position: a button label, a tag, or script. */
        String trigger(int fi, int pos) {
            Unit u = units.get(fi);
            String file = u.name;
            if (u.inScript(pos)) {
                return u.script ? "공통 스크립트 " + file : file + " 스크립트(화면 로드·이벤트)";
            }
            String c = u.code;
            int lt = c.lastIndexOf('<', pos);
            if (lt < 0 || c.indexOf('>', lt) < pos && c.indexOf('>', lt) >= 0) {
                return file;
            }
            int gt = c.indexOf('>', pos);
            if (gt < 0) {
                return file;
            }
            Matcher tm = Pattern.compile("<\\s*([A-Za-z][\\w:-]*)").matcher(c.substring(lt, Math.min(c.length(), lt + 60)));
            String tag = tm.find() ? tm.group(1).toLowerCase(Locale.ROOT) : "?";
            String label = null;
            int close = c.indexOf("</" + tag, gt);
            if (close > gt && close - gt < 600) {
                String inner = c.substring(gt + 1, close);
                Matcher mc = MSG_CODE.matcher(inner);
                label = mc.find() ? mc.group(1) : inner.replaceAll("<[^>]*>", " ").replaceAll("\\s+", " ").strip();
            }
            if (label != null && !LABEL_TEXT.matcher(label).find()) {
                label = null;
            }
            if (label == null || label.isEmpty()) {
                Matcher at = ATTR_TEXT.matcher(c.substring(lt, gt));
                label = at.find() ? at.group(1) : null;
            }
            boolean button = Set.of("a", "button", "input", "img", "span", "li").contains(tag);
            String what = label == null || label.isEmpty() ? "<" + tag + ">" : "[" + cut(label, 60) + "]";
            return file + " " + what + (button ? " 버튼" : "");
        }
    }

    // ------------------------------------------------------------ text helpers

    /** Blanks JS comments (keeps newlines and offsets); strings and template literals are kept. */
    static void blankJs(char[] c, int from, int to) {
        int i = from;
        char quote = 0;
        while (i < to) {
            char ch = c[i];
            char next = i + 1 < to ? c[i + 1] : 0;
            if (quote != 0) {
                if (ch == '\\') {
                    i += 2;
                    continue;
                }
                if (ch == quote || ch == '\n' && quote != '`') {
                    quote = 0;
                }
                i++;
                continue;
            }
            if (ch == '\'' || ch == '"' || ch == '`') {
                quote = ch;
                i++;
            } else if (ch == '/' && next == '*') {
                int end = indexOf(c, "*/", i + 2, to);
                int stop = end < 0 ? to : end + 2;
                blank(c, i, stop);
                i = stop;
            } else if (ch == '/' && next == '/' && (i == from || c[i - 1] != ':' && c[i - 1] != '\\')) {
                int stop = i;
                while (stop < to && c[stop] != '\n') {
                    stop++;
                }
                blank(c, i, stop);
                i = stop;
            } else {
                i++;
            }
        }
    }

    private static void blankBetween(char[] c, String open, String close) {
        int i = 0;
        while (true) {
            int s = indexOf(c, open, i, c.length);
            if (s < 0) {
                return;
            }
            int e = indexOf(c, close, s + open.length(), c.length);
            int stop = e < 0 ? c.length : e + close.length();
            blank(c, s, stop);
            i = stop;
        }
    }

    /** HTML comments outside script blocks (inside, {@code <!-- ... //-->} wraps live code). */
    private static void blankHtmlComments(char[] c, List<int[]> scripts) {
        int i = 0;
        while (true) {
            int s = indexOf(c, "<!--", i, c.length);
            if (s < 0) {
                return;
            }
            int e = indexOf(c, "-->", s + 4, c.length);
            int stop = e < 0 ? c.length : e + 3;
            boolean inScript = false;
            for (int[] r : scripts) {
                if (s >= r[0] && s < r[1]) {
                    inScript = true;
                    break;
                }
            }
            if (!inScript) {
                blank(c, s, stop);
            }
            i = inScript ? s + 4 : stop;
        }
    }

    private static void blank(char[] c, int from, int to) {
        for (int i = from; i < to; i++) {
            if (c[i] != '\n') {
                c[i] = ' ';
            }
        }
    }

    private static int indexOf(char[] c, String s, int from, int to) {
        outer:
        for (int i = from; i <= to - s.length(); i++) {
            for (int k = 0; k < s.length(); k++) {
                if (c[i + k] != s.charAt(k)) {
                    continue outer;
                }
            }
            return i;
        }
        return -1;
    }

    /** Index of the bracket closing the one at open (strings skipped), or -1. */
    static int match(String s, int open, char o, char cl) {
        int depth = 0;
        char quote = 0;
        for (int i = open; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (quote != 0) {
                if (ch == '\\') {
                    i++;
                } else if (ch == quote || ch == '\n' && quote != '`') {
                    quote = 0;
                }
                continue;
            }
            if (ch == '\'' || ch == '"' || ch == '`') {
                quote = ch;
            } else if (ch == o) {
                depth++;
            } else if (ch == cl) {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    private static int skipSpace(String s, int i) {
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) {
            i++;
        }
        return i;
    }

    static String ext(String name) {
        int i = name.lastIndexOf('.');
        return i < 0 ? "" : name.substring(i + 1).toLowerCase(Locale.ROOT);
    }

    /** Screen source files read for the unused guess: the scanned kinds plus TypeScript, JSX and Vue. */
    static final Set<String> UNUSED_EXT = Set.of("jsp", "jspf", "js", "html", "htm", "tag", "vm", "ftl", "ts", "tsx", "jsx", "vue", "mjs");
    private static final Pattern WORD = Pattern.compile("[A-Za-z0-9_.\\-]+");

    /**
     * Unused guess of the UNLINKED endpoints: methodId → reason, when the last fixed word of every URL of the endpoint
     * (page-unit in /api/v1/auth/page-unit, holidays before {id}) occurs in no screen source under root. A word the
     * sources have anywhere (list, detail, export) keeps it unguessed, so the guess errs on the side of "used".
     */
    public static Map<Long, String> unusedHints(Path root, List<Link> links) throws IOException {
        Map<Long, String> out = new LinkedHashMap<>();
        if (root == null || links.stream().noneMatch(l -> UNLINKED.equals(l.status()))) {
            return out;
        }
        Set<String> words = new HashSet<>();
        StringBuilder all = new StringBuilder();
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path p : walk.filter(p -> Files.isRegularFile(p) && UNUSED_EXT.contains(ext(p.getFileName().toString())) && !skipped(root, p)).toList()) {
                String s = read(p);
                if (s == null) {
                    continue;
                }
                Matcher m = WORD.matcher(s);
                while (m.find()) {
                    words.add(m.group());
                }
                all.append(s).append('\n');
            }
        }
        String text = all.toString();
        for (Link l : links) {
            if (!UNLINKED.equals(l.status()) || l.urlPath() == null) {
                continue;
            }
            List<String> missing = new ArrayList<>();
            boolean used = false;
            for (String u : l.urlPath().split(",")) {
                String w = lastFixedWord(u);
                if (w == null || words.contains(w) || text.contains(w)) {
                    used = true; // no fixed word to judge by, or the word is in the sources
                    break;
                }
                missing.add("'" + w + "'");
            }
            if (!used && !missing.isEmpty()) {
                out.put(l.methodId(), "화면 소스 어디에도 " + String.join(", ", missing) + " 없음 (URL의 마지막 고정 단어 기준)");
            }
        }
        return out;
    }

    /** Last path segment of a URL that is neither a variable nor a wildcard ("/x/{id}/files" → files), or null. */
    static String lastFixedWord(String url) {
        String p = url.strip();
        int q = p.indexOf('?');
        p = q >= 0 ? p.substring(0, q) : p;
        String[] segs = p.split("/");
        for (int i = segs.length - 1; i >= 0; i--) {
            String s = segs[i].strip();
            if (!s.isEmpty() && !s.contains("{") && !s.contains("*")) {
                return s;
            }
        }
        return null;
    }

    private static boolean skipped(Path root, Path p) {
        for (Path part : root.relativize(p)) {
            if (SKIP_DIRS.contains(part.toString())) {
                return true;
            }
        }
        return false;
    }

    private static String read(Path p) {
        try {
            if (Files.size(p) > MAX_FILE) {
                return null;
            }
            byte[] b = Files.readAllBytes(p);
            String s = new String(b, StandardCharsets.UTF_8);
            return s.indexOf('\uFFFD') >= 0 ? new String(b, Charset.forName("MS949")) : s;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static String cut(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}
