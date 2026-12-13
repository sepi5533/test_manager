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
 */
public final class BranchHintExtractor {

    static final int MAX_CODE_HINTS = 20;

    /**
     * @param kind  DYN_SQL / CODE (value comparison) / THRESHOLD (comparison followed by throw) /
     *              VALIDATOR / EXTERNAL
     * @param path  schema path of the compared parameter (null when not resolvable)
     * @param var   variable name as written
     * @param op    = / != / &gt; / &gt;= / &lt; / &lt;=
     */
    public record BranchHint(String id, String kind, String path, String var, String op, String value, Integer stepSeq,
                             String text) {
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
    private static final Pattern EQ_CONST_FIRST = Pattern.compile("\"([^\"]{1,30})\"\\s*\\.\\s*equals(?:IgnoreCase)?\\(\\s*([\\w.()]+?)\\s*\\)");
    private static final Pattern EQ_VAR_FIRST = Pattern.compile("([\\w.()]+?)\\s*\\.\\s*equals(?:IgnoreCase)?\\(\\s*\"([^\"]{1,30})\"\\s*\\)");
    private static final Pattern ENUM_CMP = Pattern.compile("([\\w.()]+?)\\s*(==|!=)\\s*([A-Z]\\w*\\.[A-Z][A-Z0-9_]*)\\b");
    private static final Pattern SWITCH = Pattern.compile("switch\\s*\\(\\s*([\\w.()]+?)\\s*\\)\\s*\\{");
    private static final Pattern CASE = Pattern.compile("case\\s+(?:\"([^\"]{1,30})\"|([A-Z][A-Z0-9_]*)|(\\d+))\\s*(?::|->)");
    private static final Pattern NUM_CMP = Pattern.compile("([\\w.()]+?)\\s*(>=|<=|>|<)\\s*(-?\\d[\\d_]*(?:\\.\\d+)?)[lLdDfF]?\\b");
    private static final Pattern COMPARE_TO = Pattern.compile(
            "([\\w.()]+?)\\.compareTo\\(\\s*(?:BigDecimal\\.valueOf\\(|new BigDecimal\\(\"?)(-?\\d[\\d_]*)\"?\\)\\s*\\)\\s*(>=|<=|>|<|==)\\s*0");

    private BranchHintExtractor() {
    }

    public static List<BranchHint> extract(TestGenFacts f, ParamSchema schema) {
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
            if (!done.add(id) || code >= MAX_CODE_HINTS) {
                continue;
            }
            Integer stepSeq = (Integer) sn[1];
            String text = stripComments(f.getSnippets().get(id));
            code += codeHints(out, seen, schema, text, stepSeq, MAX_CODE_HINTS - code);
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
        Matcher m = EQ_CONST_FIRST.matcher(text);
        while (m.find() && out.size() - before < budget) {
            add(out, seen, schema, "CODE", m.group(2), "=", m.group(1), stepSeq, line(text, m.start()));
        }
        m = EQ_VAR_FIRST.matcher(text);
        while (m.find() && out.size() - before < budget) {
            add(out, seen, schema, "CODE", m.group(1), "=", m.group(2), stepSeq, line(text, m.start()));
        }
        m = ENUM_CMP.matcher(text);
        while (m.find() && out.size() - before < budget) {
            String c = m.group(3);
            add(out, seen, schema, "CODE", m.group(1), m.group(2).equals("==") ? "=" : "!=", c.substring(c.indexOf('.') + 1), stepSeq,
                    line(text, m.start()));
        }
        m = SWITCH.matcher(text);
        while (m.find() && out.size() - before < budget) {
            String var = m.group(1);
            String body = block(text, m.end() - 1);
            Matcher c = CASE.matcher(body);
            while (c.find() && out.size() - before < budget) {
                String v = c.group(1) != null ? c.group(1) : c.group(2) != null ? c.group(2) : c.group(3);
                add(out, seen, schema, "CODE", var, "=", v, stepSeq, "switch(" + var + ") case " + v);
            }
        }
        m = NUM_CMP.matcher(text);
        while (m.find() && out.size() - before < budget) {
            if (throwsAfter(text, m.end())) {
                add(out, seen, schema, "THRESHOLD", m.group(1), m.group(2), m.group(3).replace("_", ""), stepSeq, line(text, m.start()));
            }
        }
        m = COMPARE_TO.matcher(text);
        while (m.find() && out.size() - before < budget) {
            if (throwsAfter(text, m.end())) {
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
        if (("CODE".equals(kind) || "THRESHOLD".equals(kind)) && path == null) {
            return; // comparison of a local variable: not an input branch
        }
        String key = kind + "|" + (path != null ? path : name) + "|" + op + "|" + value + (var == null ? "|" + stepSeq : "");
        if (!seen.add(key)) {
            return;
        }
        String t = text == null ? "" : text.strip();
        out.add(new BranchHint("B" + (out.size() + 1), kind, path, name, op, value, stepSeq, t.length() > 200 ? t.substring(0, 200) : t));
    }

    /** {@code req.getAmount()} → amount, {@code vo.restdeSeCode} → restdeSeCode, {@code type} → type. */
    static String varName(String expr) {
        String e = expr.strip();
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
