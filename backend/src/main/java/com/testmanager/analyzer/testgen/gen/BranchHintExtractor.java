package com.testmanager.analyzer.testgen.gen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.testgen.data.ParamSchema;
import com.testmanager.analyzer.testgen.fact.TestGenFacts;

/**
 * Branch hints (step4 5.2.3): parameter comparisons in dynamic SQL tests and method snippets,
 * thresholds guarded by a throw, validator / external steps. Regex based, at most 20 code hints.
 * Each hint gets a grounding ID B{n}.
 * <p>
 * Only comparisons of an input count: a bare name, or an accessor chain that starts at a method parameter (or at a local
 * taken from one). Rows read from the DB ({@code saved.status()}) are state, not input. A comparison that guards a throw
 * tells what the value may be: {@code if (!"Y".equals(x)) throw} = ALLOWED, {@code if ("N".equals(x)) throw} = REJECTED.
 */
public final class BranchHintExtractor {

    static final int MAX_CODE_HINTS = 20;

    /**
     * @param kind  DYN_SQL / CODE (value comparison) / ALLOWED (any other value throws) / REJECTED (this value throws) /
     *              CONDITIONAL (throws together with another condition: no case follows from it) /
     *              THRESHOLD (comparison followed by throw) / VALIDATOR / EXTERNAL
     * @param path  schema path of the compared parameter (null when not resolvable)
     * @param var   variable name as written
     * @param op    = / != / &gt; / &gt;= / &lt; / &lt;=
     */
    public record BranchHint(String id, String kind, String path, String var, String op, String value, Integer stepSeq,
                             String text) {
        /** A value the parameter can take that selects a branch. */
        public boolean branchValue() {
            return ("DYN_SQL".equals(kind) || "CODE".equals(kind) || "ALLOWED".equals(kind)) && "=".equals(op) && path != null
                    && value != null;
        }

        public Map<String, Object> summary() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", id);
            m.put("kind", kind);
            if (path != null) {
                m.put("param", path);
            }
            if (op != null) {
                m.put("op", op);
            }
            if (value != null) {
                m.put("value", value);
            }
            if (stepSeq != null) {
                m.put("step", "S" + stepSeq);
            }
            m.put("text", text);
            return m;
        }
    }

    private static final Pattern TEST_ATOM = Pattern.compile(
            "([A-Za-z_][\\w.]*)\\s*(==|!=|eq|neq)\\s*(?:'([^']*)'|\"([^\"]*)\"|(-?\\d+(?:\\.\\d+)?))");
    /** Accessor chain: {@code type}, {@code req.getType()}, {@code req.type()}, {@code map.get("type")}. */
    private static final String CHAIN = "(?<![\\w.)\"])[A-Za-z_]\\w*(?:\\s*\\.\\s*\\w+(?:\\(\\s*(?:\"[^\"]*\"\\s*(?:,\\s*\"[^\"]*\"\\s*)?)?\\))?)*";
    /** A chain, or one made null-safe: {@code Objects.toString(chain, "")}. Two groups. */
    private static final String OPERAND = "(?:(?:Objects\\.toString|String\\.valueOf)\\(\\s*(" + CHAIN + ")\\s*(?:,\\s*\"[^\"]*\"\\s*)?\\)|(" + CHAIN + "))";
    private static final Pattern EQ_CONST_FIRST = Pattern.compile("\"([^\"]{1,30})\"\\s*\\.\\s*equals(?:IgnoreCase)?\\(\\s*" + OPERAND + "\\s*\\)");
    private static final Pattern EQ_VAR_FIRST = Pattern.compile("(" + CHAIN + ")\\s*\\.\\s*equals(?:IgnoreCase)?\\(\\s*\"([^\"]{1,30})\"\\s*\\)");
    private static final Pattern CONTAINS = Pattern.compile("(?:List\\.of|Set\\.of|Arrays\\.asList)\\(((?:\\s*\"[^\"]*\"\\s*,?)+)\\)\\s*\\.\\s*contains\\(\\s*"
            + OPERAND + "\\s*\\)");
    private static final Pattern LITERAL = Pattern.compile("\"([^\"]*)\"");
    private static final Pattern ENUM_CMP = Pattern.compile("([\\w.()]+?)\\s*(==|!=)\\s*([A-Z]\\w*\\.[A-Z][A-Z0-9_]*)\\b");
    private static final Pattern SWITCH = Pattern.compile("switch\\s*\\(\\s*([\\w.()]+?)\\s*\\)\\s*\\{");
    private static final String LABEL = "(?:\"[^\"]{1,30}\"|[A-Z][A-Z0-9_]*|\\d+)";
    private static final Pattern CASE = Pattern.compile("case\\s+(" + LABEL + "(?:\\s*,\\s*" + LABEL + ")*)\\s*(?::|->)");
    private static final Pattern CASE_LABEL = Pattern.compile("\"([^\"]{1,30})\"|([A-Z][A-Z0-9_]*)|(\\d+)");
    private static final Pattern NUM_CMP = Pattern.compile("([\\w.()]+?)\\s*(>=|<=|>|<)\\s*(-?\\d[\\d_]*(?:\\.\\d+)?)[lLdDfF]?\\b");
    private static final Pattern COMPARE_TO = Pattern.compile(
            "([\\w.()]+?)\\.compareTo\\(\\s*(?:BigDecimal\\.valueOf\\(|new BigDecimal\\(\"?)(-?\\d[\\d_]*)\"?\\)\\s*\\)\\s*(>=|<=|>|<|==)\\s*0");

    /** Names of rows read before a change: their values are DB state even when passed as a parameter. */
    private static final Pattern STATE_NAME = Pattern.compile("(?:saved|stored|old|prev|previous|before|current|existing|origin|original|row|found)(?:[A-Z_0-9]\\w*)?");
    private static final Pattern LOCAL = Pattern.compile("\\b[A-Za-z_][\\w.<>\\[\\], ]*?\\s+([a-z_]\\w*)\\s*(?:=|:)\\s*([A-Za-z_]\\w*(?:\\.\\w+\\(\\))*)\\s*[;)]");
    /** Conditions next to a value check that only say the value is there. */
    private static final Pattern PRESENT = Pattern.compile("[\\w.()]+\\s*!=\\s*null|![\\w.()]+\\.is(?:Blank|Empty)\\(\\)|(?:StringUtils\\.)?hasText\\([\\w.()]+\\)");
    /** One list of codes must not use up the hint budget. */
    static final int MAX_VALUES_PER_LIST = 6;

    private BranchHintExtractor() {
    }

    public static List<BranchHint> extract(TestGenFacts f, ParamSchema schema) {
        return extract(f, schema, MAX_CODE_HINTS);
    }

    /** With another limit of hints from the code than the one cases are made from. */
    public static List<BranchHint> extract(TestGenFacts f, ParamSchema schema, int maxCodeHints) {
        List<BranchHint> out = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        // 1. dynamic SQL tests of the flow's statements
        for (TestGenFacts.Step s : f.getSteps()) {
            TestGenFacts.Sql sql = s.sqlKey() == null ? null : f.getSqls().get(s.sqlKey());
            if (sql == null || sql.dynamicTagsJson() == null) {
                continue;
            }
            for (Object o : JsonUtil.toList(sql.dynamicTagsJson())) {
                if (!(o instanceof Map<?, ?> tag) || tag.get("test") == null) {
                    continue;
                }
                Matcher m = TEST_ATOM.matcher(String.valueOf(tag.get("test")));
                while (m.find()) {
                    String value = m.group(3) != null ? m.group(3) : m.group(4) != null ? m.group(4) : m.group(5);
                    String op = m.group(2).startsWith("n") || "!=".equals(m.group(2)) ? "!=" : "=";
                    add(out, seen, schema, "DYN_SQL", m.group(1), op, value, s.stepSeq(),
                            s.sqlKey() + " <" + tag.get("tag") + " test=\"" + tag.get("test") + "\">");
                }
            }
        }
        // 2. method snippets: entry + step methods, flow order
        int code = 0;
        Set<Long> done = new LinkedHashSet<>();
        List<Object[]> snippets = new ArrayList<>();
        if (f.getEntryMethodId() != null && f.getSnippets().containsKey(f.getEntryMethodId())) {
            snippets.add(new Object[] {f.getEntryMethodId(), null});
        }
        for (TestGenFacts.Step s : f.getSteps()) {
            if (s.methodId() != null && f.getSnippets().containsKey(s.methodId())) {
                snippets.add(new Object[] {s.methodId(), s.stepSeq()});
            }
        }
        for (Object[] sn : snippets) {
            Long id = (Long) sn[0];
            if (!done.add(id) || code >= maxCodeHints) {
                continue;
            }
            Integer stepSeq = (Integer) sn[1];
            String text = stripComments(f.getSnippets().get(id));
            code += codeHints(out, seen, schema, text, stepSeq, maxCodeHints - code);
        }
        // 3. validator / external steps
        for (TestGenFacts.Step s : f.getSteps()) {
            if (s.validator()) {
                add(out, seen, schema, "VALIDATOR", null, null, null, s.stepSeq(), s.label() + " (" + s.className() + "." + s.methodName() + ")");
            } else if (s.external()) {
                add(out, seen, schema, "EXTERNAL", null, null, null, s.stepSeq(), s.label() + " (" + s.className() + "." + s.methodName() + ")");
            }
        }
        return out;
    }

    private static int codeHints(List<BranchHint> out, Set<String> seen, ParamSchema schema, String text, Integer stepSeq, int budget) {
        int before = out.size();
        Set<String> inputs = inputRoots(text);
        // a switch first: its first case is the usual one, and the first value seen becomes the normal input
        Matcher m = SWITCH.matcher(text);
        while (m.find() && out.size() - before < budget) {
            String var = m.group(1);
            if (!isInput(var, inputs)) {
                continue;
            }
            String body = block(text, m.end() - 1);
            Matcher c = CASE.matcher(body);
            while (c.find() && out.size() - before < budget) {
                Matcher l = CASE_LABEL.matcher(c.group(1));
                while (l.find() && out.size() - before < budget) {
                    String v = l.group(1) != null ? l.group(1) : l.group(2) != null ? l.group(2) : l.group(3);
                    add(out, seen, schema, "CODE", var, "=", v, stepSeq, "switch(" + var + ") case " + v);
                }
            }
        }
        m = EQ_CONST_FIRST.matcher(text);
        while (m.find() && out.size() - before < budget) {
            String var = m.group(2) != null ? m.group(2) : m.group(3);
            if (isInput(var, inputs)) {
                add(out, seen, schema, guardKind(text, m.start(), m.end()), var, "=", m.group(1), stepSeq, line(text, m.start()));
            }
        }
        m = EQ_VAR_FIRST.matcher(text);
        while (m.find() && out.size() - before < budget) {
            if (isInput(m.group(1), inputs)) {
                add(out, seen, schema, guardKind(text, m.start(), m.end()), m.group(1), "=", m.group(2), stepSeq, line(text, m.start()));
            }
        }
        m = CONTAINS.matcher(text);
        while (m.find() && out.size() - before < budget) {
            String var = m.group(2) != null ? m.group(2) : m.group(3);
            if (!isInput(var, inputs)) {
                continue;
            }
            String kind = guardKind(text, m.start(), m.end());
            Matcher v = LITERAL.matcher(m.group(1));
            for (int i = 0; i < MAX_VALUES_PER_LIST && v.find() && out.size() - before < budget; i++) {
                if (v.group(1).isBlank() || v.group(1).length() > 30) {
                    continue; // "" in the list says the input may be left out
                }
                add(out, seen, schema, kind, var, "=", v.group(1), stepSeq, line(text, m.start()));
            }
        }
        m = ENUM_CMP.matcher(text);
        while (m.find() && out.size() - before < budget) {
            String c = m.group(3);
            if (!isInput(m.group(1), inputs)) {
                continue;
            }
            add(out, seen, schema, "CODE", m.group(1), m.group(2).equals("==") ? "=" : "!=", c.substring(c.indexOf('.') + 1), stepSeq,
                    line(text, m.start()));
        }
        m = NUM_CMP.matcher(text);
        while (m.find() && out.size() - before < budget) {
            if (throwsAfter(text, m.end()) && isInput(m.group(1), inputs)) {
                add(out, seen, schema, "THRESHOLD", m.group(1), m.group(2), m.group(3).replace("_", ""), stepSeq, line(text, m.start()));
            }
        }
        m = COMPARE_TO.matcher(text);
        while (m.find() && out.size() - before < budget) {
            if (throwsAfter(text, m.end()) && isInput(m.group(1), inputs)) {
                add(out, seen, schema, "THRESHOLD", m.group(1), m.group(3), m.group(2).replace("_", ""), stepSeq, line(text, m.start()));
            }
        }
        return out.size() - before;
    }

    private static void add(List<BranchHint> out, Set<String> seen, ParamSchema schema, String kind, String var, String op,
                            String value, Integer stepSeq, String text) {
        String name = var == null ? null : varName(var);
        if (var != null && (name == null || name.isEmpty() || isLoopOrLocal(name))) {
            return;
        }
        String path = name == null ? null : schema.resolve(name);
        if (var != null && !"DYN_SQL".equals(kind) && path == null) {
            return; // comparison of a local variable: not an input branch
        }
        String key = kind + "|" + (path != null ? path : name) + "|" + op + "|" + value + (var == null ? "|" + stepSeq : "");
        if (!seen.add(key)) {
            return;
        }
        String t = text == null ? "" : text.strip();
        out.add(new BranchHint("B" + (out.size() + 1), kind, path, name, op, value, stepSeq, t.length() > 200 ? t.substring(0, 200) : t));
    }

    /**
     * Names an input can be read from: the method's parameters, plus locals and loop variables taken from them by
     * accessors only ({@code Item item : req.items()}). Null when the snippet has no signature: nothing is known.
     */
    static Set<String> inputRoots(String text) {
        // "name(params) [throws X] {" of the declaration: the first "(...)" that a "{" follows, annotations skipped
        int brace = -1;
        int open = -1;
        for (int i = 0; i < text.length() && brace < 0; i++) {
            char c = text.charAt(i);
            if (c == '(') {
                int close = closing(text, i);
                if (close < 0) {
                    return null;
                }
                if (text.substring(close + 1).matches("(?s)\\s*(?:throws\\s+[\\w.,\\s]+)?\\{.*")) {
                    open = i;
                    brace = close;
                }
                i = close;
            } else if (c == '{' || c == ';') {
                return null;
            }
        }
        if (brace < 0) {
            return null;
        }
        Set<String> roots = new LinkedHashSet<>();
        for (String p : split(text.substring(open + 1, brace), ",")) {
            Matcher n = Pattern.compile("([A-Za-z_]\\w*)\\s*$").matcher(p);
            if (n.find()) {
                roots.add(n.group(1));
            }
        }
        roots.removeIf(r -> STATE_NAME.matcher(r).matches());
        Matcher l = LOCAL.matcher(text.substring(brace));
        while (l.find()) {
            String from = l.group(2);
            if (roots.contains(from.contains(".") ? from.substring(0, from.indexOf('.')) : from) && !STATE_NAME.matcher(l.group(1)).matches()) {
                roots.add(l.group(1));
            }
        }
        return roots;
    }

    /** A bare name stays a candidate (the schema decides); a chain must start at an input. */
    private static boolean isInput(String expr, Set<String> roots) {
        Matcher m = Pattern.compile("[A-Za-z_]\\w*(?:\\(\\))?(?:\\s*\\.\\s*\\w+(?:\\([^()]*\\))?)*$").matcher(expr.strip());
        if (!m.find()) {
            return false;
        }
        String e = m.group().replaceAll("\\s", "");
        if (!e.contains(".")) {
            return true;
        }
        String root = e.substring(0, e.indexOf('.'));
        if (STATE_NAME.matcher(root).matches()) {
            return false;
        }
        return roots == null || roots.contains(root);
    }

    /** What the comparison at {@code [start, end)} means for the value when its {@code if} throws; CODE otherwise. */
    static String guardKind(String text, int start, int end) {
        int open = start;
        int cond = -1;
        while ((open = enclosing(text, open)) >= 0) {
            if (text.substring(Math.max(0, open - 12), open).matches("(?s).*\\bif\\s*")) {
                cond = open;
                break;
            }
        }
        int close = cond < 0 ? -1 : closing(text, cond);
        if (close < 0 || !text.substring(close + 1, Math.min(text.length(), close + 40)).matches("(?s)\\s*\\{?\\s*throw\\b.*")) {
            return "CODE";
        }
        String atom = text.substring(start, end).strip();
        String c = clause(text.substring(cond + 1, close), atom, start - cond - 1);
        if (c.startsWith("!(") && closing(c, 1) == c.length() - 1) {
            // !(A || B): every alternative is an allowed value
            for (String p : split(c.substring(2, c.length() - 1), "||")) {
                if (!sameCheck(p.strip(), atom, false)) {
                    return "CONDITIONAL";
                }
            }
            return "ALLOWED";
        }
        List<String> parts = new ArrayList<>(split(c, "&&"));
        parts.replaceAll(String::strip);
        parts.removeIf(p -> PRESENT.matcher(p).matches());
        if (parts.size() == 1) {
            boolean not = parts.get(0).startsWith("!");
            return sameCheck(parts.get(0), atom, not) ? not ? "ALLOWED" : "REJECTED" : "CONDITIONAL";
        }
        return parts.stream().allMatch(p -> sameCheck(p, atom, true)) ? "ALLOWED" : "CONDITIONAL";
    }

    /** The top-level {@code ||} alternative around the comparison, without its own parentheses. */
    private static String clause(String cond, String atom, int pos) {
        int at = 0;
        for (String p : split(cond, "||")) {
            if (pos >= at && pos < at + p.length()) {
                String c = p.strip();
                if (c.startsWith("(") && closing(c, 0) == c.length() - 1) {
                    int lead = p.indexOf('(') + 1;
                    return clause(c.substring(1, c.length() - 1), atom, pos - at - lead);
                }
                return c;
            }
            at += p.length() + 2;
        }
        return cond.strip();
    }

    /** {@code part} is a value check (negated or not) of the same operand as {@code atom}, and nothing more. */
    private static boolean sameCheck(String part, String atom, boolean negated) {
        if (part.startsWith("!") != negated) {
            return false;
        }
        String a = operand(atom);
        return a != null && a.equals(operand(negated ? part.substring(1).strip() : part));
    }

    private static String operand(String check) {
        Matcher m = EQ_CONST_FIRST.matcher(check);
        if (m.matches()) {
            return m.group(2) != null ? m.group(2) : m.group(3);
        }
        m = CONTAINS.matcher(check);
        if (m.matches()) {
            return m.group(2) != null ? m.group(2) : m.group(3);
        }
        m = EQ_VAR_FIRST.matcher(check);
        return m.matches() ? m.group(1) : null;
    }

    /** Splits at {@code sep} outside parentheses, brackets, generics and string literals. */
    private static List<String> split(String s, String sep) {
        List<String> out = new ArrayList<>();
        int depth = 0;
        int from = 0;
        boolean str = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' && (i == 0 || s.charAt(i - 1) != '\\')) {
                str = !str;
            }
            if (str) {
                continue;
            }
            if (c == '(' || c == '[' || c == '{' || c == '<' && ",".equals(sep)) {
                depth++;
            } else if (c == ')' || c == ']' || c == '}' || c == '>' && ",".equals(sep)) {
                depth--;
            } else if (depth == 0 && s.startsWith(sep, i)) {
                out.add(s.substring(from, i));
                i += sep.length() - 1;
                from = i + 1;
            }
        }
        out.add(s.substring(from));
        return out;
    }

    /** Index of the parenthesis that closes the one at {@code open}, or -1. */
    private static int closing(String s, int open) {
        int depth = 0;
        boolean str = false;
        for (int i = open; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' && s.charAt(i - (i > 0 ? 1 : 0)) != '\\') {
                str = !str;
            } else if (!str && c == '(') {
                depth++;
            } else if (!str && c == ')' && --depth == 0) {
                return i;
            }
        }
        return -1;
    }

    /** Index of the innermost open parenthesis around {@code pos}, or -1 at a statement start. */
    private static int enclosing(String s, int pos) {
        int depth = 0;
        for (int i = pos - 1; i >= 0; i--) {
            char c = s.charAt(i);
            if (c == ')') {
                depth++;
            } else if (c == '(' && depth-- == 0) {
                return i;
            } else if (depth == 0 && (c == ';' || c == '{' || c == '}')) {
                return -1;
            }
        }
        return -1;
    }

    /**
     * {@code req.getAmount()} → amount, {@code vo.restdeSeCode} → restdeSeCode, {@code type} → type,
     * {@code map.get("type")} → type.
     */
    static String varName(String expr) {
        String e = expr.strip().replaceAll("\\s", "");
        Matcher key = Pattern.compile("\\.(?:get|getParameter|getString|getOrDefault)\\(\"([^\"]*)\"(?:,\"[^\"]*\")?\\)$").matcher(e);
        if (key.find()) {
            return key.group(1).matches("[A-Za-z_]\\w*") ? key.group(1) : null;
        }
        while (e.matches(".*\\.(?:trim|strip|toUpperCase|toLowerCase|toString)\\(\\)")) {
            e = e.substring(0, e.lastIndexOf('.'));
        }
        if (e.endsWith("()")) {
            e = e.substring(0, e.length() - 2);
        }
        String last = e.contains(".") ? e.substring(e.lastIndexOf('.') + 1) : e;
        if (last.matches("(get|is)[A-Z]\\w*")) {
            String base = last.startsWith("is") ? last.substring(2) : last.substring(3);
            return Character.toLowerCase(base.charAt(0)) + base.substring(1);
        }
        return last.matches("[A-Za-z_]\\w*") ? last : null;
    }

    private static boolean isLoopOrLocal(String name) {
        return name.length() <= 1 || Set.of("this", "size", "length", "count", "n", "i", "j", "idx", "index", "result", "cnt").contains(name);
    }

    private static boolean throwsAfter(String text, int pos) {
        int end = Math.min(text.length(), pos + 160);
        String after = text.substring(pos, end);
        int close = after.indexOf('}');
        String scope = close > 0 ? after.substring(0, close) : after;
        return scope.contains("throw ");
    }

    private static String block(String text, int brace) {
        int depth = 0;
        for (int i = brace; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}' && --depth == 0) {
                return text.substring(brace, i + 1);
            }
        }
        return text.substring(brace);
    }

    private static String line(String text, int pos) {
        int s = text.lastIndexOf('\n', pos) + 1;
        int e = text.indexOf('\n', pos);
        return text.substring(s, e < 0 ? text.length() : e);
    }

    static String stripComments(String s) {
        if (s == null) {
            return "";
        }
        return s.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", "");
    }
}
