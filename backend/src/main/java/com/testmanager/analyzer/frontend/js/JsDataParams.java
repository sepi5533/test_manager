package com.testmanager.analyzer.frontend.js;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.mozilla.javascript.Token;
import org.mozilla.javascript.ast.AstNode;
import org.mozilla.javascript.ast.FunctionCall;
import org.mozilla.javascript.ast.KeywordLiteral;
import org.mozilla.javascript.ast.Name;
import org.mozilla.javascript.ast.NewExpression;
import org.mozilla.javascript.ast.NumberLiteral;
import org.mozilla.javascript.ast.ObjectLiteral;
import org.mozilla.javascript.ast.ObjectProperty;
import org.mozilla.javascript.ast.ParenthesizedExpression;
import org.mozilla.javascript.ast.PropertyGet;
import org.mozilla.javascript.ast.StringLiteral;

/**
 * Request data expression → parameter keys and their value sources (design 5.6):
 * ELEMENT (#id.val()), FORM (serialize / FormData: expanded to the form's named inputs by the
 * adapter), CONST and UNKNOWN.
 */
public final class JsDataParams {

    /** One request parameter seen on the screen side. FORM rows have name "*" and a form reference. */
    public record Param(String name, String valueSource, String elementRef, String constValue) {
    }

    private JsDataParams() {
    }

    public static List<Param> extract(AstNode data, JsScope scope) {
        List<Param> out = new ArrayList<>();
        collect(data, scope, out, 0);
        return out;
    }

    private static void collect(AstNode n, JsScope scope, List<Param> out, int depth) {
        if (n == null || depth > 6) {
            return;
        }
        if (n instanceof ParenthesizedExpression pe) {
            collect(pe.getExpression(), scope, out, depth + 1);
        } else if (n instanceof ObjectLiteral ol) {
            for (ObjectProperty p : ol.getElements()) {
                String key = JsAnalyzer.key(p.getLeft());
                if (key != null) {
                    out.add(value(key, p.getRight(), scope, 0));
                }
            }
        } else if (n instanceof NewExpression ne && "FormData".equals(JsAnalyzer.dotted(ne.getTarget()))) {
            String ref = ne.getArguments().isEmpty() ? null
                    : JsAnalyzer.JsRefs.refOf(ne.getArguments().get(0), scope.function, scope.function.unit);
            out.add(new Param("*", "FORM", ref, null));
        } else if (n instanceof FunctionCall fc) {
            String name = JsAnalyzer.dotted(fc.getTarget());
            String prop = fc.getTarget() instanceof PropertyGet pg ? pg.getProperty().getIdentifier() : null;
            if (prop != null && prop.startsWith("serialize")) {
                String ref = JsAnalyzer.JsRefs.refOf(((PropertyGet) fc.getTarget()).getTarget(), scope.function,
                        scope.function.unit);
                out.add(new Param("*", "FORM", ref, null));
            } else if ("JSON.stringify".equals(name) && !fc.getArguments().isEmpty()) {
                collect(fc.getArguments().get(0), scope, out, depth + 1);
            } else if (("$.param".equals(name) || "jQuery.param".equals(name)) && !fc.getArguments().isEmpty()) {
                collect(fc.getArguments().get(0), scope, out, depth + 1);
            }
        } else if (n instanceof Name nm) {
            JsScope.Binding b = scope.bindings.get(nm.getIdentifier());
            if (b != null) {
                collect(b.node(), b.scope(), out, depth + 1);
                return;
            }
            AstNode init = scope.lookup(nm.getIdentifier());
            if (init != null && init != n) {
                collect(init, scope, out, depth + 1);
            }
        } else if (n instanceof StringLiteral || n instanceof org.mozilla.javascript.ast.InfixExpression) {
            String s = JsEvaluator.eval(n, scope);
            out.addAll(queryParams(s));
        }
    }

    private static Param value(String key, AstNode v, JsScope scope, int depth) {
        AstNode n = v;
        while (n instanceof ParenthesizedExpression pe) {
            n = pe.getExpression();
        }
        if (n instanceof StringLiteral s) {
            return new Param(key, "CONST", null, s.getValue());
        }
        if (n instanceof NumberLiteral num) {
            return new Param(key, "CONST", null, num.getValue());
        }
        if (n instanceof KeywordLiteral k && (k.getType() == Token.TRUE || k.getType() == Token.FALSE)) {
            return new Param(key, "CONST", null, k.getType() == Token.TRUE ? "true" : "false");
        }
        if (n instanceof FunctionCall fc && fc.getTarget() instanceof PropertyGet pg
                && ("val".equals(pg.getProperty().getIdentifier()) || "text".equals(pg.getProperty().getIdentifier()))
                && fc.getArguments().isEmpty()) {
            String ref = JsAnalyzer.JsRefs.refOf(pg.getTarget(), scope.function, scope.function.unit);
            return new Param(key, ref == null ? "UNKNOWN" : "ELEMENT", ref, null);
        }
        if (n instanceof PropertyGet pg && ("value".equals(pg.getProperty().getIdentifier())
                || "checked".equals(pg.getProperty().getIdentifier()))) {
            String ref = JsAnalyzer.JsRefs.refOf(pg.getTarget(), scope.function, scope.function.unit);
            if (ref == null) {
                String d = JsAnalyzer.dotted(pg.getTarget()); // frm.restdeNm.value
                if (d != null && d.contains(".")) {
                    ref = "name=" + d.substring(d.lastIndexOf('.') + 1);
                }
            }
            return new Param(key, ref == null ? "UNKNOWN" : "ELEMENT", ref, null);
        }
        if (n instanceof Name nm && depth < 4) {
            JsScope.Binding b = scope.bindings.get(nm.getIdentifier());
            if (b != null) {
                return value(key, b.node(), b.scope(), depth + 1);
            }
            AstNode init = scope.lookup(nm.getIdentifier());
            if (init != null && init != n) {
                return value(key, init, scope, depth + 1);
            }
        }
        return new Param(key, "UNKNOWN", null, null);
    }

    /** "a=1&amp;b={*}" → a CONST 1, b UNKNOWN. Also used for URL query strings. */
    public static List<Param> queryParams(String s) {
        List<Param> out = new ArrayList<>();
        if (s == null) {
            return out;
        }
        String q = s.contains("?") ? s.substring(s.indexOf('?') + 1) : s.contains("=") ? s : "";
        Map<String, String> seen = new LinkedHashMap<>();
        for (String part : q.split("&")) {
            int eq = part.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String k = part.substring(0, eq).trim();
            String v = part.substring(eq + 1).trim();
            if (k.matches("[\\w.\\[\\]\\-]+")) {
                seen.putIfAbsent(k, v);
            }
        }
        seen.forEach((k, v) -> out.add(v.isEmpty() || v.contains(JsEvaluator.ANY) || v.contains("_E_")
                ? new Param(k, "UNKNOWN", null, null) : new Param(k, "CONST", null, v)));
        return out;
    }
}
