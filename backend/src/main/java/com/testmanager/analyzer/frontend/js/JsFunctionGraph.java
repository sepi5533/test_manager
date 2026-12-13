package com.testmanager.analyzer.frontend.js;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.mozilla.javascript.ast.AstNode;

/**
 * Function call graph of one screen's script set (inline blocks, event attributes and referenced
 * .js files). From a handler it walks depth first, at most {@code maxDepth} calls deep, and returns
 * the call sites it reaches with the call chain and the argument bindings of the reaching path
 * (design 5.5 이벤트 연결).
 */
public class JsFunctionGraph {

    /** A call site reached from a handler. */
    public record Reached(JsCallSite site, List<String> chain, JsScope scope) {
    }

    private final Map<String, JsFunction> byName = new LinkedHashMap<>();
    private final Map<String, AstNode> globals = new HashMap<>();
    private final int maxDepth;

    public JsFunctionGraph(List<JsUnit> units, int maxDepth) {
        this.maxDepth = maxDepth;
        for (JsUnit u : units) {
            globals.putAll(u.globals);
            for (JsFunction f : u.functions) {
                if (!f.anonymous()) {
                    byName.put(f.name, f); // later definitions win, as in the browser
                }
            }
        }
    }

    public Map<String, AstNode> globals() {
        return globals;
    }

    public JsFunction function(String name) {
        if (name == null) {
            return null;
        }
        JsFunction f = byName.get(name);
        if (f == null && name.startsWith("window.")) {
            f = byName.get(name.substring(7));
        }
        if (f == null && name.startsWith("this.")) {
            String last = name.substring(5);
            List<JsFunction> c = byName.values().stream().filter(x -> x.name.endsWith("." + last)).toList();
            f = c.size() == 1 ? c.get(0) : null;
        }
        return f;
    }

    public JsScope scopeOf(JsFunction f) {
        return new JsScope(f, globals, null);
    }

    /** Call sites reachable from {@code start} (itself included). */
    public List<Reached> trace(JsFunction start) {
        List<Reached> out = new ArrayList<>();
        record Item(JsFunction fn, JsScope scope, List<String> chain) {
        }
        Deque<Item> stack = new ArrayDeque<>();
        stack.push(new Item(start, scopeOf(start), List.of(label(start))));
        int guard = 0;
        while (!stack.isEmpty() && guard++ < 2000) {
            Item it = stack.pop();
            for (JsCallSite s : it.fn.sites) {
                out.add(new Reached(s, it.chain, it.scope));
            }
            if (it.chain.size() > maxDepth) {
                continue;
            }
            List<JsFunction.Invoke> inv = it.fn.invokes;
            for (int i = inv.size() - 1; i >= 0; i--) {
                JsFunction.Invoke call = inv.get(i);
                JsFunction callee = function(call.callee());
                if (callee == null || it.chain.contains(label(callee))) {
                    continue;
                }
                Map<String, JsScope.Binding> b = new HashMap<>();
                List<AstNode> args = call.call().getArguments();
                for (int p = 0; p < callee.params.size() && p < args.size(); p++) {
                    b.put(callee.params.get(p), new JsScope.Binding(args.get(p), it.scope));
                }
                List<String> chain = new ArrayList<>(it.chain);
                chain.add(label(callee));
                stack.push(new Item(callee, new JsScope(callee, globals, b), chain));
            }
        }
        return out;
    }

    private static String label(JsFunction f) {
        return f.anonymous() ? "(anonymous)@" + f.unit.file + ":" + f.line() : f.name;
    }
}
