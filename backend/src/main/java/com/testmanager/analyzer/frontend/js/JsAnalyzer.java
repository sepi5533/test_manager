package com.testmanager.analyzer.frontend.js;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.mozilla.javascript.Token;
import org.mozilla.javascript.ast.Assignment;
import org.mozilla.javascript.ast.AstNode;
import org.mozilla.javascript.ast.ElementGet;
import org.mozilla.javascript.ast.FunctionCall;
import org.mozilla.javascript.ast.FunctionNode;
import org.mozilla.javascript.ast.KeywordLiteral;
import org.mozilla.javascript.ast.Name;
import org.mozilla.javascript.ast.NewExpression;
import org.mozilla.javascript.ast.NumberLiteral;
import org.mozilla.javascript.ast.ObjectLiteral;
import org.mozilla.javascript.ast.ObjectProperty;
import org.mozilla.javascript.ast.ParenthesizedExpression;
import org.mozilla.javascript.ast.PropertyGet;
import org.mozilla.javascript.ast.StringLiteral;
import org.mozilla.javascript.ast.VariableInitializer;

import com.testmanager.analyzer.config.AnalyzerProperties.WrapperRule;

/**
 * Extracts functions, server call sites and event bindings from one JavaScript block (design 5.5).
 * Pure logic over the Rhino AST; URL and data expressions are kept as nodes and evaluated later by
 * {@link JsEvaluator} in the scope of the handler chain that reaches them.
 */
public class JsAnalyzer {

    private static final Set<String> JQ = Set.of("$", "jQuery");
    private static final Map<String, String> JQ_EVENTS = Map.ofEntries(
            Map.entry("click", "CLICK"), Map.entry("dblclick", "CLICK"), Map.entry("change", "CHANGE"),
            Map.entry("submit", "SUBMIT"), Map.entry("keyup", "ENTER"), Map.entry("keydown", "ENTER"),
            Map.entry("keypress", "ENTER"), Map.entry("blur", "CUSTOM"), Map.entry("focus", "CUSTOM"),
            Map.entry("input", "CHANGE"));
    private static final Set<String> JQ_BIND = Set.of("on", "bind", "live", "delegate", "one");
    private static final Set<String> HTTP = Set.of("GET", "POST", "PUT", "PATCH", "DELETE");

    private final WrapperRules wrappers;

    public JsAnalyzer(List<WrapperRule> rules) {
        this.wrappers = new WrapperRules(rules);
    }

    /** Parse and analyze. {@code original} is the unmasked text of the same length (JSP) or null. */
    public JsUnit analyze(String file, String code, String original, int baseLine) {
        RhinoJsParser.Parsed p = RhinoJsParser.parse(code, file);
        JsUnit u = new JsUnit(file, code, original, baseLine, p.root(), p.errors());
        JsFunction global = new JsFunction("<global:" + file + ":" + baseLine + ">", null, u);
        u.functions.add(global);
        if (p.root() == null) {
            u.regexUrls.addAll(JsRegexScanner.urls(code));
            return u;
        }
        // pass 1: functions (so call sites can be attributed to their owner)
        p.root().visit(n -> {
            if (n instanceof FunctionNode fn) {
                JsFunction f = new JsFunction(functionName(fn, u), fn, u);
                for (AstNode param : fn.getParams()) {
                    if (param instanceof Name nm) {
                        f.params.add(nm.getIdentifier());
                    }
                }
                u.functions.add(f);
                u.byNode.put(fn, f);
            }
            return true;
        });
        // pass 2: variables, invokes, call sites, bindings
        p.root().visit(n -> {
            JsFunction owner = ownerOf(n, u);
            if (n instanceof VariableInitializer vi && vi.getTarget() instanceof Name nm && vi.getInitializer() != null) {
                (owner.node == null ? u.globals : owner.locals).put(nm.getIdentifier(), vi.getInitializer());
            } else if (n instanceof Assignment a) {
                assignment(a, owner, u);
            } else if (n instanceof FunctionCall fc && !(n instanceof NewExpression)) {
                call(fc, owner, u);
            }
            return true;
        });
        return u;
    }

    // ------------------------------------------------------------------ naming

    private static String functionName(FunctionNode fn, JsUnit u) {
        if (fn.getFunctionName() != null) {
            return fn.getFunctionName().getIdentifier();
        }
        AstNode parent = fn.getParent();
        while (parent instanceof ParenthesizedExpression) {
            parent = parent.getParent();
        }
        if (parent instanceof VariableInitializer vi && vi.getTarget() instanceof Name nm) {
            return nm.getIdentifier();
        }
        if (parent instanceof Assignment a && a.getRight() == fn) {
            String d = dotted(a.getLeft());
            if (d != null) {
                return d.startsWith("window.") ? d.substring(7) : d;
            }
        }
        if (parent instanceof ObjectProperty op && op.getRight() == fn) {
            String key = key(op.getLeft());
            String owner = objectOwner((ObjectLiteral) op.getParent());
            if (key != null) {
                return owner == null ? key : owner + "." + key;
            }
        }
        return "<anonymous:" + u.file + ":" + u.lineOf(fn) + ">";
    }

    private static String objectOwner(ObjectLiteral obj) {
        AstNode p = obj.getParent();
        if (p instanceof VariableInitializer vi && vi.getTarget() instanceof Name nm) {
            return nm.getIdentifier();
        }
        if (p instanceof Assignment a && a.getRight() == obj) {
            return dotted(a.getLeft());
        }
        return null;
    }

    private static JsFunction ownerOf(AstNode n, JsUnit u) {
        FunctionNode fn = n instanceof FunctionNode self ? self.getEnclosingFunction() : n.getEnclosingFunction();
        JsFunction f = fn == null ? null : u.byNode.get(fn);
        return f == null ? u.global() : f;
    }

    // ------------------------------------------------------------------ assignments

    private void assignment(Assignment a, JsFunction owner, JsUnit u) {
        if (a.getType() != Token.ASSIGN) {
            return;
        }
        AstNode left = a.getLeft();
        String d = dotted(left);
        if (left instanceof Name nm) {
            (owner.node == null ? u.globals : owner.locals).put(nm.getIdentifier(), a.getRight());
        }
        if (d == null) {
            return;
        }
        if (isLocation(d)) {
            site(u, owner, "LOCATION", "SCREEN", "NAVIGATE", "GET", a.getRight(), null, null, null, a);
        } else if (left instanceof PropertyGet pg && "action".equals(pg.getProperty().getIdentifier())) {
            // form.action = url → remembered until form.submit() of the same function
            owner.locals.put("<action:" + JsRefs.refOf(pg.getTarget(), owner, u) + ">", a.getRight());
            owner.locals.put("<action:*>", a.getRight());
        } else if (d.equals("window.onload") || d.equals("onload") || d.equals("document.onload")) {
            binding(u, owner, null, "LOAD", "LISTENER", a.getRight(), a);
        } else if (left instanceof PropertyGet pg && pg.getProperty().getIdentifier().startsWith("on")) {
            String ev = eventOf(pg.getProperty().getIdentifier().substring(2));
            String ref = JsRefs.refOf(pg.getTarget(), owner, u);
            if (ev != null && ref != null) {
                binding(u, owner, ref, ev, "LISTENER", a.getRight(), a);
            }
        }
    }

    static boolean isLocation(String d) {
        String s = d.replaceFirst("^(window|top|parent|self|opener|document)\\.", "")
                .replaceFirst("^(window|top|parent|self|opener|document)\\.", "");
        return s.equals("location") || s.equals("location.href");
    }

    // ------------------------------------------------------------------ calls

    private void call(FunctionCall fc, JsFunction owner, JsUnit u) {
        String name = dotted(fc.getTarget());
        List<AstNode> args = fc.getArguments();
        String prop = fc.getTarget() instanceof PropertyGet pg ? pg.getProperty().getIdentifier() : null;
        WrapperRule rule = name == null ? null : wrappers.find(name);

        if (rule != null) {
            wrapper(rule, fc, args, owner, u);
            return;
        }
        if (name != null && (name.equals("$.ajax") || name.equals("jQuery.ajax"))) {
            AstNode settings = args.isEmpty() ? null : args.get(args.size() - 1);
            AstNode url = args.size() >= 2 ? args.get(0) : prop(settings, "url");
            String method = upper(literal(firstNonNull(prop(settings, "type"), prop(settings, "method"))));
            site(u, owner, "AJAX", purposeOf(settings), null, method == null ? "GET" : method, url,
                    prop(settings, "data"), null, null, fc);
            return;
        }
        if (name != null && name.matches("(\\$|jQuery)\\.(post|get|getJSON)")) {
            AstNode a0 = args.isEmpty() ? null : args.get(0);
            boolean settings = a0 instanceof ObjectLiteral;
            AstNode url = settings ? prop(a0, "url") : a0;
            AstNode data = settings ? prop(a0, "data")
                    : args.size() >= 2 && !(args.get(1) instanceof FunctionNode) ? args.get(1) : null;
            site(u, owner, "AJAX", "DATA", null, name.endsWith("post") ? "POST" : "GET", url, data, null, null, fc);
            return;
        }
        if ("ajaxSubmit".equals(prop) || "ajaxForm".equals(prop)) {
            AstNode settings = args.isEmpty() ? null : args.get(0);
            String method = upper(literal(firstNonNull(prop(settings, "type"), prop(settings, "method"))));
            String form = JsRefs.refOf(((PropertyGet) fc.getTarget()).getTarget(), owner, u);
            site(u, owner, "AJAX", "DATA", null, method == null ? "POST" : method, prop(settings, "url"), null,
                    form, null, fc);
            return;
        }
        if (name != null && (name.equals("fetch") || name.equals("window.fetch"))) {
            AstNode init = args.size() >= 2 ? args.get(1) : null;
            String method = upper(literal(prop(init, "method")));
            site(u, owner, "FETCH", "DATA", null, method == null ? "GET" : method, args.isEmpty() ? null : args.get(0),
                    prop(init, "body"), null, null, fc);
            return;
        }
        if ("open".equals(prop) && args.size() >= 2 && HTTP.contains(upper(literal(args.get(0))) == null ? ""
                : upper(literal(args.get(0))))) {
            site(u, owner, "FETCH", "DATA", null, upper(literal(args.get(0))), args.get(1), null, null, null, fc);
            return;
        }
        if (name != null && (name.equals("window.open") || name.equals("open") || name.endsWith(".window.open"))) {
            site(u, owner, "WINDOW_OPEN", "SCREEN", "POPUP", "GET", args.isEmpty() ? null : args.get(0), null, null,
                    null, fc);
            return;
        }
        if (name != null && (name.endsWith("location.replace") || name.endsWith("location.assign"))) {
            site(u, owner, "LOCATION", "SCREEN", "NAVIGATE", "GET", args.isEmpty() ? null : args.get(0), null, null,
                    null, fc);
            return;
        }
        if ("submit".equals(prop) && args.isEmpty()) {
            formSubmit(fc, owner, u);
            return;
        }
        if (("attr".equals(prop) || "prop".equals(prop)) && args.size() == 2 && "action".equals(literal(args.get(0)))) {
            String ref = JsRefs.refOf(((PropertyGet) fc.getTarget()).getTarget(), owner, u);
            owner.locals.put("<action:" + ref + ">", args.get(1));
            owner.locals.put("<action:*>", args.get(1));
            return;
        }
        if (jqueryBinding(fc, name, prop, args, owner, u)) {
            return;
        }
        if ("addEventListener".equals(prop) && args.size() >= 2) {
            String ev = literal(args.get(0));
            AstNode target = ((PropertyGet) fc.getTarget()).getTarget();
            String td = dotted(target);
            if (("document".equals(td) || "window".equals(td)) && ev != null
                    && (ev.equals("DOMContentLoaded") || ev.equals("load"))) {
                binding(u, owner, null, "LOAD", "LISTENER", args.get(1), fc);
            } else {
                String ref = JsRefs.refOf(target, owner, u);
                String type = ev == null ? null : eventOf(ev);
                if (ref != null && type != null) {
                    binding(u, owner, ref, type, "LISTENER", args.get(1), fc);
                }
            }
            return;
        }
        if (name != null) {
            owner.invokes.add(new JsFunction.Invoke(name, fc));
        }
    }

    private void wrapper(WrapperRule rule, FunctionCall fc, List<AstNode> args, JsFunction owner, JsUnit u) {
        AstNode url = null;
        AstNode data = null;
        if (rule.getUrlArg() != null && rule.getUrlArg() < args.size()) {
            url = args.get(rule.getUrlArg());
        }
        if (rule.getDataArg() != null && rule.getDataArg() < args.size()) {
            data = args.get(rule.getDataArg());
        }
        AstNode obj = args.stream().filter(a -> a instanceof ObjectLiteral).findFirst().orElse(null);
        if (url == null && rule.getUrlProp() != null) {
            url = prop(obj, rule.getUrlProp());
        }
        if (data == null && rule.getDataProp() != null) {
            data = prop(obj, rule.getDataProp());
        }
        String purpose = rule.getPurpose() == null ? "DATA" : rule.getPurpose().toUpperCase(Locale.ROOT);
        String rel = rule.getRelType() != null ? rule.getRelType().toUpperCase(Locale.ROOT)
                : "SCREEN".equals(purpose) ? "NAVIGATE" : null;
        site(u, owner, "WRAPPER", purpose, rel, upper(rule.getMethod()), url, data, null, rule.getName(), fc);
    }

    private void formSubmit(FunctionCall fc, JsFunction owner, JsUnit u) {
        AstNode target = ((PropertyGet) fc.getTarget()).getTarget();
        AstNode url = null;
        String ref;
        if (target instanceof FunctionCall inner && inner.getTarget() instanceof PropertyGet ipg
                && ("attr".equals(ipg.getProperty().getIdentifier()) || "prop".equals(ipg.getProperty().getIdentifier()))
                && inner.getArguments().size() == 2 && "action".equals(literal(inner.getArguments().get(0)))) {
            url = inner.getArguments().get(1); // $('#frm').attr('action', url).submit()
            ref = JsRefs.refOf(ipg.getTarget(), owner, u);
        } else {
            ref = JsRefs.refOf(target, owner, u);
            url = owner.locals.get("<action:" + ref + ">");
            if (url == null) {
                url = owner.locals.get("<action:*>");
            }
        }
        if (ref == null && url == null) {
            return; // not a form we can follow
        }
        site(u, owner, "FORM", "SCREEN", "NAVIGATE", null, url, null, ref, null, fc);
    }

    private boolean jqueryBinding(FunctionCall fc, String name, String prop, List<AstNode> args, JsFunction owner,
                                  JsUnit u) {
        // $(function(){...}) / jQuery(fn)
        if (name != null && JQ.contains(name) && args.size() == 1 && isFunctionLike(args.get(0))) {
            binding(u, owner, null, "LOAD", "JQUERY", args.get(0), fc);
            return true;
        }
        if (prop == null) {
            return false;
        }
        AstNode recv = ((PropertyGet) fc.getTarget()).getTarget();
        boolean docOrWin = recv instanceof FunctionCall rc && JQ.contains(String.valueOf(dotted(rc.getTarget())))
                && rc.getArguments().size() == 1
                && ("document".equals(dotted(rc.getArguments().get(0))) || "window".equals(dotted(rc.getArguments().get(0))));
        if ("ready".equals(prop) && args.size() == 1) {
            binding(u, owner, null, "LOAD", "JQUERY", args.get(0), fc);
            return true;
        }
        if (docOrWin && "load".equals(prop) && args.size() == 1) {
            binding(u, owner, null, "LOAD", "JQUERY", args.get(0), fc);
            return true;
        }
        if (JQ_EVENTS.containsKey(prop) && args.size() >= 1 && isFunctionLike(args.get(args.size() - 1))) {
            String ref = JsRefs.refOf(recv, owner, u);
            if (ref != null) {
                binding(u, owner, ref, JQ_EVENTS.get(prop), "JQUERY", args.get(args.size() - 1), fc);
            }
            return true;
        }
        if (JQ_BIND.contains(prop) && args.size() >= 2 && isFunctionLike(args.get(args.size() - 1))) {
            String events = literal(args.get(0));
            if (events == null) {
                return false;
            }
            String ref;
            if (args.size() >= 3 && literal(args.get(1)) != null) {
                ref = JsRefs.selectorRef(literal(args.get(1))); // delegated: $(document).on('click', '#btn', fn)
            } else {
                ref = JsRefs.refOf(recv, owner, u);
            }
            for (String ev : events.trim().split("\\s+")) {
                String base = ev.contains(".") ? ev.substring(0, ev.indexOf('.')) : ev;
                if (docOrWin && base.equals("load")) {
                    binding(u, owner, null, "LOAD", "JQUERY", args.get(args.size() - 1), fc);
                } else if (ref != null && eventOf(base) != null) {
                    binding(u, owner, ref, eventOf(base), "JQUERY", args.get(args.size() - 1), fc);
                }
            }
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ recording

    private static void site(JsUnit u, JsFunction owner, String type, String purpose, String rel, String method,
                             AstNode url, AstNode data, String form, String wrapper, AstNode at) {
        JsCallSite s = new JsCallSite(type, purpose, rel, method, url, data, form, wrapper, owner, u.lineOf(at), null);
        owner.sites.add(s);
        u.sites.add(s);
    }

    private static void binding(JsUnit u, JsFunction owner, String ref, String event, String bind, AstNode handler,
                                AstNode at) {
        AstNode h = handler;
        while (h instanceof ParenthesizedExpression pe) {
            h = pe.getExpression();
        }
        String name = null;
        JsFunction fn = null;
        if (h instanceof FunctionNode f) {
            fn = u.byNode.get(f);
        } else {
            name = dotted(h);
        }
        if (name == null && fn == null) {
            return;
        }
        u.bindings.add(new JsBinding(ref, event, bind, name, fn, u.lineOf(at), u.file));
    }

    // ------------------------------------------------------------------ AST helpers

    /** "a.b.c" for Name/PropertyGet chains, "this.x" for this, else null. */
    static String dotted(AstNode n) {
        if (n instanceof Name nm) {
            return nm.getIdentifier();
        }
        if (n instanceof KeywordLiteral k && k.getType() == Token.THIS) {
            return "this";
        }
        if (n instanceof PropertyGet pg) {
            String t = dotted(pg.getTarget());
            return t == null ? null : t + "." + pg.getProperty().getIdentifier();
        }
        if (n instanceof ParenthesizedExpression pe) {
            return dotted(pe.getExpression());
        }
        return null;
    }

    static AstNode prop(AstNode obj, String key) {
        if (obj instanceof ObjectLiteral ol) {
            for (ObjectProperty p : ol.getElements()) {
                if (key.equals(key(p.getLeft()))) {
                    return p.getRight();
                }
            }
        }
        return null;
    }

    static String key(AstNode n) {
        if (n instanceof Name nm) {
            return nm.getIdentifier();
        }
        if (n instanceof StringLiteral s) {
            return s.getValue();
        }
        if (n instanceof NumberLiteral num) {
            return num.getValue();
        }
        return null;
    }

    static String literal(AstNode n) {
        return n instanceof StringLiteral s ? s.getValue() : null;
    }

    private static boolean isFunctionLike(AstNode n) {
        AstNode h = n;
        while (h instanceof ParenthesizedExpression pe) {
            h = pe.getExpression();
        }
        return h instanceof FunctionNode || h instanceof Name || h instanceof PropertyGet;
    }

    private static String purposeOf(AstNode settings) {
        String dt = literal(prop(settings, "dataType"));
        AstNode pd = prop(settings, "processData");
        return pd instanceof KeywordLiteral k && k.getType() == Token.FALSE && dt == null ? "FILE" : "DATA";
    }

    private static String eventOf(String ev) {
        String e = ev.toLowerCase(Locale.ROOT);
        return switch (e) {
            case "click", "dblclick" -> "CLICK";
            case "submit" -> "SUBMIT";
            case "change", "input" -> "CHANGE";
            case "keyup", "keydown", "keypress" -> "ENTER";
            default -> e.isEmpty() ? null : "CUSTOM";
        };
    }

    private static AstNode firstNonNull(AstNode a, AstNode b) {
        return a != null ? a : b;
    }

    private static String upper(String s) {
        return s == null ? null : s.toUpperCase(Locale.ROOT);
    }

    /** Wrapper rules by name. */
    static final class WrapperRules {
        private final Map<String, WrapperRule> byName = new HashMap<>();

        WrapperRules(List<WrapperRule> rules) {
            if (rules != null) {
                rules.stream().filter(r -> r.getName() != null).forEach(r -> byName.put(r.getName(), r));
            }
        }

        WrapperRule find(String dotted) {
            WrapperRule r = byName.get(dotted);
            if (r == null && dotted.startsWith("window.")) {
                r = byName.get(dotted.substring(7));
            }
            return r;
        }
    }

    /** Element references from selector expressions. */
    static final class JsRefs {
        private JsRefs() {
        }

        static String refOf(AstNode n, JsFunction owner, JsUnit u) {
            return refOf(n, owner, u, 0);
        }

        private static String refOf(AstNode n, JsFunction owner, JsUnit u, int depth) {
            if (n == null || depth > 5) {
                return null;
            }
            if (n instanceof ParenthesizedExpression pe) {
                return refOf(pe.getExpression(), owner, u, depth + 1);
            }
            if (n instanceof FunctionCall fc) {
                String t = dotted(fc.getTarget());
                List<AstNode> a = fc.getArguments();
                if (t != null && JQ.contains(t) && !a.isEmpty()) {
                    String lit = literal(a.get(0));
                    return lit != null ? selectorRef(lit) : refOf(a.get(0), owner, u, depth + 1);
                }
                if (("document.getElementById".equals(t)) && !a.isEmpty() && literal(a.get(0)) != null) {
                    return "#" + literal(a.get(0));
                }
                if (("document.querySelector".equals(t)) && !a.isEmpty() && literal(a.get(0)) != null) {
                    return selectorRef(literal(a.get(0)));
                }
                if (fc.getTarget() instanceof PropertyGet pg) {
                    String p = pg.getProperty().getIdentifier();
                    if (p.equals("get") || p.equals("eq") || p.equals("first")) {
                        return refOf(pg.getTarget(), owner, u, depth + 1);
                    }
                }
                return null;
            }
            if (n instanceof ElementGet eg) {
                String t = dotted(eg.getTarget());
                if ("document.forms".equals(t)) {
                    String k = key(eg.getElement());
                    return k == null ? null : eg.getElement() instanceof NumberLiteral ? "form:" + k : "name=" + k;
                }
                return refOf(eg.getTarget(), owner, u, depth + 1); // $('#frm')[0]
            }
            String d = dotted(n);
            if (d == null) {
                return null;
            }
            if (d.startsWith("document.forms.")) {
                return "name=" + d.substring("document.forms.".length());
            }
            if (d.startsWith("document.") && d.indexOf('.', 9) < 0) {
                String nm = d.substring(9);
                return Set.of("body", "documentElement", "location", "forms", "head").contains(nm) ? null : "name=" + nm;
            }
            if (n instanceof Name nm) {
                AstNode init = owner.locals.get(nm.getIdentifier());
                if (init == null) {
                    init = u.globals.get(nm.getIdentifier());
                }
                return init == null ? null : refOf(init, owner, u, depth + 1);
            }
            return null;
        }

        /** "#id" / "name=x" from a CSS selector, else null. */
        static String selectorRef(String sel) {
            String s = sel.trim();
            if (s.isEmpty()) {
                return null;
            }
            String first = s.split("[\\s,>]+")[0];
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("#([\\w\\-:.]+)").matcher(first);
            if (m.find()) {
                return "#" + m.group(1);
            }
            m = java.util.regex.Pattern.compile("\\[name\\s*=\\s*['\"]?([\\w\\-.\\[\\]]+?)['\"]?\\]").matcher(s);
            if (m.find()) {
                return "name=" + m.group(1);
            }
            return null;
        }
    }
}
