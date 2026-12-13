package com.testmanager.analyzer.frontend.js;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.mozilla.javascript.ast.AstNode;
import org.mozilla.javascript.ast.AstRoot;
import org.mozilla.javascript.ast.FunctionNode;

/**
 * One parsed JavaScript block (inline &lt;script&gt;, event attribute or .js file) with the facts
 * {@link JsAnalyzer} found in it. Offsets of AST nodes are relative to {@link #code}; {@link #baseOffset}
 * and {@link #baseLine} place the block in its file so lines and original text can be reported.
 */
public class JsUnit {

    final String file;
    final String code;
    final String original;
    final int baseLine;
    final AstRoot root;
    final int parseErrors;
    private final int[] lineStarts;

    /** Global pseudo function (top-level statements) first, then declared/assigned functions. */
    final List<JsFunction> functions = new ArrayList<>();
    final Map<FunctionNode, JsFunction> byNode = new IdentityHashMap<>();
    final Map<String, AstNode> globals = new LinkedHashMap<>();
    final List<JsCallSite> sites = new ArrayList<>();
    final List<JsBinding> bindings = new ArrayList<>();
    final List<String> regexUrls = new ArrayList<>();

    /**
     * @param code     masked code that was parsed
     * @param original same-length original text (JSP before masking) used for URL_EXPR, or null
     */
    JsUnit(String file, String code, String original, int baseLine, AstRoot root, int parseErrors) {
        this.file = file;
        this.code = code;
        this.original = original != null && original.length() == code.length() ? original : code;
        this.baseLine = baseLine;
        this.root = root;
        this.parseErrors = parseErrors;
        List<Integer> starts = new ArrayList<>();
        starts.add(0);
        for (int i = 0; i < code.length(); i++) {
            if (code.charAt(i) == '\n') {
                starts.add(i + 1);
            }
        }
        lineStarts = starts.stream().mapToInt(Integer::intValue).toArray();
    }

    public String file() {
        return file;
    }

    public boolean parsed() {
        return root != null;
    }

    public int parseErrors() {
        return parseErrors;
    }

    public List<JsFunction> functions() {
        return functions;
    }

    public List<JsCallSite> sites() {
        return sites;
    }

    public List<JsBinding> bindings() {
        return bindings;
    }

    public List<String> regexUrls() {
        return regexUrls;
    }

    public JsFunction global() {
        return functions.isEmpty() ? null : functions.get(0);
    }

    public int lineOf(AstNode node) {
        return lineAt(node.getAbsolutePosition());
    }

    int lineAt(int pos) {
        int lo = 0;
        int hi = lineStarts.length - 1;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (lineStarts[mid] <= pos) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return baseLine + lo;
    }

    /** Original source text of the node (before JSP masking), single-spaced. */
    public String textOf(AstNode node) {
        int s = Math.max(0, node.getAbsolutePosition());
        int e = Math.min(original.length(), s + Math.max(0, node.getLength()));
        return original.substring(s, e).replaceAll("\\s+", " ").trim();
    }
}
