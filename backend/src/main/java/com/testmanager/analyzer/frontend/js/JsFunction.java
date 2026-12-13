package com.testmanager.analyzer.frontend.js;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.mozilla.javascript.ast.AstNode;
import org.mozilla.javascript.ast.FunctionCall;
import org.mozilla.javascript.ast.FunctionNode;

/** A function of the screen's scripts (or the top-level code of one block, {@code node == null}). */
public class JsFunction {

    final String name;
    final FunctionNode node;
    final JsUnit unit;
    final List<String> params = new ArrayList<>();
    final Map<String, AstNode> locals = new LinkedHashMap<>();
    final List<Invoke> invokes = new ArrayList<>();
    final List<JsCallSite> sites = new ArrayList<>();

    /** A call to another (possibly user) function: {@code fn_search(1)}, {@code comAjax.call({...})}. */
    public record Invoke(String callee, FunctionCall call) {
    }

    JsFunction(String name, FunctionNode node, JsUnit unit) {
        this.name = name;
        this.node = node;
        this.unit = unit;
    }

    public String name() {
        return name;
    }

    public JsUnit unit() {
        return unit;
    }

    public List<String> params() {
        return params;
    }

    public int line() {
        return node == null ? unit.baseLine : unit.lineOf(node);
    }

    public List<Invoke> invokes() {
        return invokes;
    }

    public List<JsCallSite> sites() {
        return sites;
    }

    public boolean anonymous() {
        return name == null || name.startsWith("<");
    }
}
