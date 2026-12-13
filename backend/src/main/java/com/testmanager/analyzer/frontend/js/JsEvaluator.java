package com.testmanager.analyzer.frontend.js;

import java.util.Locale;

import org.mozilla.javascript.Token;
import org.mozilla.javascript.ast.AstNode;
import org.mozilla.javascript.ast.ConditionalExpression;
import org.mozilla.javascript.ast.FunctionCall;
import org.mozilla.javascript.ast.InfixExpression;
import org.mozilla.javascript.ast.Name;
import org.mozilla.javascript.ast.NumberLiteral;
import org.mozilla.javascript.ast.ParenthesizedExpression;
import org.mozilla.javascript.ast.PropertyGet;
import org.mozilla.javascript.ast.StringLiteral;
import org.mozilla.javascript.ast.TemplateCharacters;
import org.mozilla.javascript.ast.TemplateLiteral;

/**
 * URL expression → string (design 5.5 URL 식 해석): literals, concatenation, template literals,
 * constants of the same script set and caller arguments are followed; the rest becomes {@code {*}}.
 * Functions whose name mentions the context path evaluate to "" (the context path is removed anyway).
 */
public final class JsEvaluator {

    public static final String ANY = "{*}";
    private static final int MAX_DEPTH = 12;

    private JsEvaluator() {
    }

    public static String eval(AstNode n, JsScope scope) {
        return eval(n, scope, 0);
    }

    private static String eval(AstNode n, JsScope scope, int depth) {
        if (n == null || depth > MAX_DEPTH) {
            return ANY;
        }
        if (n instanceof StringLiteral s) {
            return s.getValue();
        }
        if (n instanceof NumberLiteral num) {
            return num.getValue();
        }
        if (n instanceof ParenthesizedExpression pe) {
            return eval(pe.getExpression(), scope, depth + 1);
        }
        if (n instanceof TemplateLiteral t) {
            StringBuilder sb = new StringBuilder();
            for (AstNode e : t.getElements()) {
                sb.append(e instanceof TemplateCharacters tc ? tc.getValue() : eval(e, scope, depth + 1));
            }
            return sb.toString();
        }
        if (n instanceof InfixExpression ie && ie.getType() == Token.ADD) {
            return eval(ie.getLeft(), scope, depth + 1) + eval(ie.getRight(), scope, depth + 1);
        }
        if (n instanceof ConditionalExpression ce) {
            String a = eval(ce.getTrueExpression(), scope, depth + 1);
            String b = eval(ce.getFalseExpression(), scope, depth + 1);
            return a.equals(b) ? a : ANY;
        }
        if (n instanceof Name nm) {
            String id = nm.getIdentifier();
            JsScope.Binding b = scope.bindings.get(id);
            if (b != null) {
                return eval(b.node(), b.scope(), depth + 1);
            }
            if (scope.isParam(id)) {
                return ANY;
            }
            AstNode init = scope.lookup(id);
            return init == null || init == n ? ANY : eval(init, scope, depth + 1);
        }
        if (n instanceof PropertyGet pg) {
            // URLS.save where var URLS = { save: '/x.do' }
            if (pg.getTarget() instanceof Name obj) {
                AstNode init = scope.lookup(obj.getIdentifier());
                AstNode v = JsAnalyzer.prop(init, pg.getProperty().getIdentifier());
                if (v != null) {
                    return eval(v, scope, depth + 1);
                }
            }
            return ANY;
        }
        if (n instanceof FunctionCall fc) {
            String name = JsAnalyzer.dotted(fc.getTarget());
            if (name != null && name.toLowerCase(Locale.ROOT).contains("contextpath")) {
                return "";
            }
            return ANY;
        }
        return ANY;
    }
}
