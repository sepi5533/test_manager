package com.testmanager.analyzer.frontend.js;

import java.util.HashMap;
import java.util.Map;

import org.mozilla.javascript.ast.AstNode;

/**
 * Evaluation scope of a function reached through a handler chain: its locals, the screen's
 * globals and the values the caller passed for its parameters (inter-procedural constants).
 */
public final class JsScope {

    /** A parameter bound to an argument expression evaluated in the caller's scope. */
    public record Binding(AstNode node, JsScope scope) {
    }

    final JsFunction function;
    final Map<String, AstNode> globals;
    final Map<String, Binding> bindings;

    public JsScope(JsFunction function, Map<String, AstNode> globals, Map<String, Binding> bindings) {
        this.function = function;
        this.globals = globals;
        this.bindings = bindings == null ? new HashMap<>() : bindings;
    }

    public JsFunction function() {
        return function;
    }

    AstNode lookup(String name) {
        AstNode n = function.locals.get(name);
        return n != null ? n : globals.get(name);
    }

    boolean isParam(String name) {
        return function.params.contains(name);
    }
}
