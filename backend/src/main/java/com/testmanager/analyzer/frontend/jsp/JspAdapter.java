package com.testmanager.analyzer.frontend.jsp;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Attribute;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.parser.Parser;
import org.mozilla.javascript.ast.Name;

import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.HashUtil;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.frontend.FrontendGlobs;
import com.testmanager.analyzer.frontend.adapter.FrontendAdapter;
import com.testmanager.analyzer.frontend.adapter.FrontendConfig;
import com.testmanager.analyzer.frontend.adapter.FrontendInventory;
import com.testmanager.analyzer.frontend.adapter.ScreenExtraction;
import com.testmanager.analyzer.frontend.js.JsAnalyzer;
import com.testmanager.analyzer.frontend.js.JsBinding;
import com.testmanager.analyzer.frontend.js.JsCallSite;
import com.testmanager.analyzer.frontend.js.JsDataParams;
import com.testmanager.analyzer.frontend.js.JsEvaluator;
import com.testmanager.analyzer.frontend.js.JsFunction;
import com.testmanager.analyzer.frontend.js.JsFunctionGraph;
import com.testmanager.analyzer.frontend.js.JsScope;
import com.testmanager.analyzer.frontend.js.JsUnit;
import com.testmanager.analyzer.frontend.model.ApiCallFact;
import com.testmanager.analyzer.frontend.model.ElementFact;
import com.testmanager.analyzer.frontend.model.EventFact;
import com.testmanager.analyzer.frontend.model.ParamBindingFact;
import com.testmanager.analyzer.frontend.model.ScreenFact;
import com.testmanager.analyzer.frontend.model.ScreenRelFact;
import com.testmanager.analyzer.model.IssueCollector;

/**
 * Phase-1 adapter: Spring MVC JSP screens (design 5). Pure logic over the source tree; IDs come
 * from the caller and every fact carries the file and line it was read from.
 */
public class JspAdapter implements FrontendAdapter {

    private static final Pattern GRID_INIT = Pattern.compile(
            "\\$\\(\\s*['\"]#([\\w\\-]+)['\"]\\s*\\)\\s*\\.(?:jqGrid|DataTable|dataTable|datagrid|kendoGrid|w2grid)\\("
                    + "|AUIGrid\\.create\\(\\s*['\"]#?([\\w\\-]+)['\"]"
                    + "|Grid\\(\\s*\\{[^}]*?el\\s*:\\s*document\\.getElementById\\(\\s*['\"]([\\w\\-]+)['\"]");

    private final AnalyzerProperties.Frontend settings;
    private final JsAnalyzer js;
    private final Map<Path, JsUnit> jsFiles = new ConcurrentHashMap<>();
    private final Set<String> wrapperCandidates = ConcurrentHashMap.newKeySet();
    private final List<Pattern> libraryExcludes;
    private final List<Pattern> layoutPatterns;
    private final List<Pattern> commonPaths;

    public JspAdapter(AnalyzerProperties.Frontend settings) {
        this.settings = settings;
        this.js = new JsAnalyzer(settings.getJsp().getAjaxWrappers());
        this.libraryExcludes = FrontendGlobs.compile(settings.getJsp().getLibraryExcludes());
        this.layoutPatterns = FrontendGlobs.compile(settings.getJsp().getLayoutPatterns());
        this.commonPaths = FrontendGlobs.compile(settings.getCommonPaths());
    }

    @Override
    public String techType() {
        return "JSP";
    }

    @Override
    public boolean supports(FrontendInventory inventory) {
        return !inventory.jspFiles().isEmpty();
    }

    @Override
    public FrontendConfig readConfig(FrontendInventory inventory, IssueCollector issues) {
        return ViewResolverConfigReader.read(inventory, settings, issues);
    }

    // ------------------------------------------------------------------ FE_SCANNED

    @Override
    public List<ScreenFact> discoverScreens(FrontendInventory inv, FrontendConfig config, LongSupplier ids,
                                            IssueCollector issues) {
        Path webRoot = config.getWebRoot();
        Path viewRoot = webRoot.resolve(stripSlash(config.getViewPrefix())).normalize();
        List<ScreenFact> out = new ArrayList<>();
        for (Path file : inv.jspFiles()) {
            ScreenFact s = new ScreenFact();
            s.setScreenId(ids.getAsLong());
            s.setTechType("JSP");
            s.setFile(file);
            s.setFilePath(Texts.cut(inv.rel(file), 1000));
            boolean underWeb = file.normalize().startsWith(webRoot.normalize());
            s.setWebPath(underWeb ? "/" + webRoot.relativize(file).toString().replace('\\', '/') : null);
            String keyPath;
            if (file.normalize().startsWith(viewRoot)) {
                keyPath = viewRoot.relativize(file).toString().replace('\\', '/');
            } else if (underWeb) {
                keyPath = webRoot.relativize(file).toString().replace('\\', '/');
            } else {
                keyPath = inv.rel(file);
            }
            String fileName = file.getFileName().toString();
            String base = fileName.contains(".") ? fileName.substring(0, fileName.lastIndexOf('.')) : fileName;
            String noExt = keyPath.substring(0, keyPath.length() - (fileName.length() - base.length()));
            int slash = noExt.lastIndexOf('/');
            s.setFolderPath(slash < 0 ? "" : Texts.cut(noExt.substring(0, slash + 1), 500));
            s.setFileName(Texts.cut(base, 200));
            s.setScreenKey(Texts.cutBytes("JSP:" + noExt, 1000));
            s.setScreenKeyHash(HashUtil.sha256Hex(s.getScreenKey()));
            if (file.normalize().startsWith(viewRoot) && fileName.endsWith(config.getViewSuffix())) {
                s.setViewName(Texts.cut(noExt, 500));
            }
            s.setLayout(config.getLayoutWebPaths().contains(s.getWebPath())
                    || FrontendGlobs.any(layoutPatterns, keyPath) || (s.getWebPath() != null && FrontendGlobs.any(layoutPatterns, s.getWebPath())));
            s.setCommon(FrontendGlobs.any(commonPaths, noExt) || FrontendGlobs.any(commonPaths, s.getFolderPath()));
            ScreenTypeClassifier.Decision d = fileName.endsWith(".jspf") ? new ScreenTypeClassifier.Decision("I", "NAME_SUFFIX")
                    : ScreenTypeClassifier.byName(base, settings.getJsp().getTypeSuffix());
            if (d != null) {
                s.setScreenType(d.type());
                s.setTypeRule(d.rule());
            }
            out.add(s);
        }
        return out;
    }

    // ------------------------------------------------------------------ FE_PARSED

    @Override
    public ScreenExtraction extract(ScreenFact screen, List<ScreenFact> all, FrontendInventory inv,
                                    FrontendConfig config, LongSupplier ids, IssueCollector issues) {
        ScreenExtraction out = ScreenExtraction.empty();
        String src = inv.readJsp(screen.getFile(), issues);
        screen.setContentHash(HashUtil.sha256Hex(src));
        JspMasker.Masked masked = JspMasker.mask(src, config.getContextPathExprs());
        Document doc;
        try {
            doc = Jsoup.parse(masked.text(), "", Parser.htmlParser().setTrackPosition(true));
        } catch (RuntimeException e) {
            screen.setParseStatus("FAILED");
            issues.warn(ErrorCode.FE_001, "JSP 파싱 실패: " + e.getMessage(), screen.getFilePath(), null, screen.getScreenKey());
            return out;
        }
        boolean partial = masked.scriptletOutput();
        String file = screen.getFilePath();

        // ---- scripts
        List<JsUnit> units = new ArrayList<>();
        List<JsUnit> pageUnits = new ArrayList<>();
        StringBuilder scriptText = new StringBuilder();
        for (Element sc : doc.getElementsByTag("script")) {
            String srcAttr = sc.attr("src").trim();
            if (!srcAttr.isEmpty()) {
                JsUnit u = jsFile(srcAttr, screen, config, inv, issues);
                if (u != null) {
                    units.add(u);
                    scriptText.append(u.functions().isEmpty() ? "" : "\n");
                }
                continue;
            }
            if (!sc.sourceRange().isTracked()) {
                continue;
            }
            // the end tag range of raw-text elements is not reliable: look for "</script" after the start tag
            int s = sc.sourceRange().endPos();
            int e = indexOfIgnoreCase(masked.text(), "</script", s);
            if (e < 0) {
                e = masked.text().length();
            }
            if (e <= s) {
                continue;
            }
            String code = masked.text().substring(s, e);
            scriptText.append(code).append('\n');
            JsUnit u = js.analyze(file, code, src.substring(s, e), sc.sourceRange().end().lineNumber());
            if (!u.parsed()) {
                partial = true;
                issues.warn(ErrorCode.FE_001, "스크립트 파싱 실패, 정규식 보조 추출", file, sc.sourceRange().end().lineNumber(),
                        screen.getScreenKey());
            }
            units.add(u);
            pageUnits.add(u);
        }

        // ---- elements
        Set<String> gridIds = new HashSet<>();
        Matcher g = GRID_INIT.matcher(scriptText);
        while (g.find()) {
            for (int i = 1; i <= 3; i++) {
                if (g.group(i) != null) {
                    gridIds.add(g.group(i));
                }
            }
        }
        JspElementExtractor.Result elements = JspElementExtractor.extract(doc, screen.getScreenId(), file, gridIds, ids, issues);
        out.elements().addAll(elements.elements());

        // ---- event attributes (onclick=..., href="javascript:...", body onload)
        record AttrEvent(Element el, String type, JsUnit unit) {
        }
        List<AttrEvent> attrEvents = new ArrayList<>();
        for (Element el : doc.getAllElements()) {
            for (Attribute a : el.attributes()) {
                String k = a.getKey().toLowerCase(Locale.ROOT);
                String v = a.getValue();
                String type = null;
                if (k.startsWith("on") && !v.isBlank()) {
                    type = attrEventType(k, v, el);
                } else if (k.equals("href") && v.trim().toLowerCase(Locale.ROOT).startsWith("javascript:")) {
                    v = v.trim().substring("javascript:".length());
                    type = v.isBlank() || v.matches("\\s*void\\(0\\);?\\s*") ? null : "CLICK";
                }
                if (type == null) {
                    continue;
                }
                int line = el.sourceRange().isTracked() ? el.sourceRange().start().lineNumber() : 0;
                JsUnit u = js.analyze(file, v, null, line);
                units.add(u);
                pageUnits.add(u);
                attrEvents.add(new AttrEvent(el, type, u));
            }
        }

        JsFunctionGraph graph = new JsFunctionGraph(units, settings.getJsp().getCallChainMaxDepth());
        Set<JsCallSite> reachedSites = java.util.Collections.newSetFromMap(new IdentityHashMap<>());

        // ---- attribute events
        for (AttrEvent ae : attrEvents) {
            ElementFact el = elements.of(ae.el());
            JsFunction global = ae.unit().global();
            String handlerName = global.unit().functions().size() >= 1 && !invokes(global).isEmpty()
                    ? invokes(global).get(0) : "(inline)";
            EventFact ev = event(screen, el, "LOAD".equals(ae.type()) ? null : el, ae.type(), "ATTRIBUTE", handlerName,
                    file, ae.unit().functions().isEmpty() ? null : global.line(), ids);
            out.events().add(ev);
            traceCalls(ev, global, graph, screen, elements, out, reachedSites, ids);
        }

        // ---- script bindings ($('#x').on('click', fn), addEventListener, ready, window.onload)
        for (JsUnit u : units) {
            for (JsBinding b : u.bindings()) {
                ElementFact el = b.elementRef() == null ? null : elements.find(b.elementRef());
                JsFunction handler = b.handler() != null ? b.handler() : graph.function(b.handlerName());
                String hn = b.handlerName() != null ? b.handlerName()
                        : handler == null ? "(anonymous)" : handler.anonymous() ? "(anonymous)@" + b.file() + ":" + b.line() : handler.name();
                if (b.elementRef() != null && el == null) {
                    continue; // element of an included screen or created dynamically
                }
                EventFact ev = event(screen, el, el, b.eventType(), b.bindType(), hn,
                        handler == null ? b.file() : handler.unit().file(), handler == null ? b.line() : handler.line(), ids);
                out.events().add(ev);
                if (handler != null) {
                    traceCalls(ev, handler, graph, screen, elements, out, reachedSites, ids);
                }
            }
        }

        // ---- top-level code runs on load; remaining page functions are recorded without an event
        EventFact topLevel = null;
        for (JsUnit u : pageUnits) {
            for (JsCallSite s : u.sites()) {
                if (reachedSites.contains(s)) {
                    continue;
                }
                Long eventId = null;
                if (s.owner() == u.global() && u.bindings().stream().noneMatch(b -> b.handler() == u.global())) {
                    if (topLevel == null) {
                        topLevel = event(screen, null, null, "LOAD", "ATTRIBUTE", "(top-level)", file, u.global().line(), ids);
                        out.events().add(topLevel);
                    }
                    eventId = topLevel.getEventId();
                }
                ApiCallFact c = call(screen, s, graph.scopeOf(s.owner()), List.of(), elements, eventId, ids);
                out.calls().add(c);
            }
            for (String url : u.regexUrls()) {
                ApiCallFact c = new ApiCallFact();
                c.setCallId(ids.getAsLong());
                c.setScreenId(screen.getScreenId());
                c.setCallType("AJAX");
                c.setPurpose("DATA");
                c.setUrlExpr(Texts.cut(url, 2000));
                c.setRawUrl(url);
                c.setFilePath(file);
                out.calls().add(c);
            }
        }

        // ---- forms with an action attribute and real links
        for (ElementFact f : elements.elements()) {
            if ("FORM".equals(f.getElementType()) && f.getFormAction() != null && isUrl(f.getFormAction())) {
                EventFact ev = event(screen, f, f, "SUBMIT", "ATTRIBUTE", "(form action)", file, f.getLineNo(), ids);
                out.events().add(ev);
                ApiCallFact c = baseCall(screen, "FORM", "SCREEN", f.getFormMethod(), f.getFormAction(), f.getFormAction(),
                        ev.getEventId(), file, f.getLineNo(), ids);
                c.setRelType("NAVIGATE");
                for (ElementFact field : elements.fieldsOf(f)) {
                    addParam(c, field.getNameAttr(), "FORM", field.getElementId(), null);
                }
                out.calls().add(c);
            }
        }
        for (Element a : doc.getElementsByTag("a")) {
            String href = a.attr("href").trim();
            if (!isUrl(href)) {
                continue;
            }
            ElementFact el = elements.of(a);
            Integer line = a.sourceRange().isTracked() ? a.sourceRange().start().lineNumber() : null;
            EventFact ev = event(screen, el, el, "CLICK", "ATTRIBUTE", "(href)", file, line, ids);
            out.events().add(ev);
            String target = a.attr("target").trim().toLowerCase(Locale.ROOT);
            ApiCallFact c = baseCall(screen, "LOCATION", "SCREEN", "GET", href, href, ev.getEventId(), file, line, ids);
            c.setRelType(target.equals("_blank") || target.startsWith("pop") ? "POPUP" : "NAVIGATE");
            for (JsDataParams.Param p : JsDataParams.queryParams(href)) {
                addParam(c, p.name(), p.valueSource(), null, p.constValue());
            }
            out.calls().add(c);
        }

        // ---- relations: includes and URL based screen relations
        for (JspMasker.Include inc : masked.includes()) {
            ScreenRelFact r = new ScreenRelFact();
            r.setRelId(ids.getAsLong());
            r.setFromScreenId(screen.getScreenId());
            r.setRelType("INCLUDE");
            r.setFilePath(file);
            r.setLineNo(inc.line());
            String target = resolveInclude(inc.path(), screen.getWebPath());
            r.setTargetRef(target);
            ScreenFact to = all.stream().filter(x -> target != null && target.equals(x.getWebPath())).findFirst().orElse(null);
            if (to != null) {
                r.setToScreenId(to.getScreenId());
                r.setResolveStatus("RESOLVED");
                r.setConfidence("HIGH");
            } else {
                r.setToUrl(Texts.cut(inc.path(), 1000));
                issues.warn(ErrorCode.FE_002, "include 대상 JSP 없음: " + inc.path(), file, inc.line(), screen.getScreenKey());
            }
            out.rels().add(r);
        }
        for (ApiCallFact c : out.calls()) {
            if (!"SCREEN".equals(c.getPurpose())) {
                continue;
            }
            ScreenRelFact r = new ScreenRelFact();
            r.setRelId(ids.getAsLong());
            r.setFromScreenId(screen.getScreenId());
            r.setRelType(c.getRelType() == null ? "NAVIGATE" : c.getRelType());
            r.setToUrl(Texts.cut(c.getRawUrl(), 1000));
            r.setCall(c);
            r.setFilePath(c.getFilePath());
            r.setLineNo(c.getLineNo());
            out.events().stream().filter(e -> c.getEventId() != null && c.getEventId() == e.getEventId()).findFirst()
                    .ifPresent(e -> r.setTriggerElementId(e.getElementId()));
            out.rels().add(r);
        }

        // ---- wrapper candidates (FE-020)
        for (JsUnit u : units) {
            for (JsFunction f : u.functions()) {
                for (JsCallSite s : siteList(f)) {
                    if (s.urlNode() instanceof Name n && f.params().contains(n.getIdentifier()) && !f.anonymous()
                            && Set.of("AJAX", "WINDOW_OPEN", "FETCH").contains(s.callType())
                            && wrapperCandidates.add(f.name())) {
                        issues.info(ErrorCode.FE_020, "공통 래퍼 후보: " + f.name() + "(url-arg: " + f.params().indexOf(n.getIdentifier())
                                + ", " + s.callType() + ")", u.file(), f.line(), f.name());
                    }
                }
            }
        }

        // ---- screen metadata
        screen.setScreenName(Texts.cut(screenName(doc), 300));
        if (screen.getTypeRule() == null) {
            ScreenTypeClassifier.Decision d = ScreenTypeClassifier.byContent(doc);
            if (d != null) {
                screen.setScreenType(d.type());
                screen.setTypeRule(d.rule());
            }
        }
        screen.setElementCount(out.elements().size());
        screen.setApiCallCount(out.calls().size());
        screen.setParseStatus(partial ? "PARTIAL" : "OK");
        return out;
    }

    // ------------------------------------------------------------------ helpers

    private void traceCalls(EventFact ev, JsFunction handler, JsFunctionGraph graph, ScreenFact screen,
                            JspElementExtractor.Result elements, ScreenExtraction out, Set<JsCallSite> reached, LongSupplier ids) {
        List<String> chain = null;
        for (JsFunctionGraph.Reached r : graph.trace(handler)) {
            reached.add(r.site());
            out.calls().add(call(screen, r.site(), r.scope(), r.chain(), elements, ev.getEventId(), ids));
            chain = chain == null || r.chain().size() > chain.size() ? r.chain() : chain;
        }
        if (chain != null) {
            ev.setCallChainJson(JsonUtil.toJson(chain));
        }
    }

    private static ApiCallFact call(ScreenFact screen, JsCallSite s, JsScope scope, List<String> chain,
                                    JspElementExtractor.Result elements, Long eventId, LongSupplier ids) {
        ElementFact form = elements.find(s.formRef());
        String url;
        String expr;
        if (s.urlNode() != null) {
            url = JsEvaluator.eval(s.urlNode(), scope);
            expr = s.owner().unit().textOf(s.urlNode());
        } else if (form != null && form.getFormAction() != null) {
            url = form.getFormAction();
            expr = "<form action=\"" + form.getFormAction() + "\">";
        } else {
            url = null;
            expr = null;
        }
        String method = s.method() != null ? s.method() : form != null ? form.getFormMethod() : null;
        if ("FORM".equals(s.callType()) && method == null) {
            method = "GET";
        }
        ApiCallFact c = baseCall(screen, s.callType(), s.purpose(), method, expr, url, eventId,
                s.owner().unit().file(), s.line(), ids);
        c.setRelType(s.relType());
        c.setWrapperName(Texts.cut(s.wrapperName(), 200));
        if (s.dataNode() != null) {
            for (JsDataParams.Param p : JsDataParams.extract(s.dataNode(), scope)) {
                if ("FORM".equals(p.valueSource())) {
                    for (ElementFact f : elements.fieldsOf(elements.find(p.elementRef()))) {
                        addParam(c, f.getNameAttr(), "FORM", f.getElementId(), null);
                    }
                } else {
                    ElementFact el = elements.find(p.elementRef());
                    addParam(c, p.name(), p.valueSource(), el == null ? null : el.getElementId(), p.constValue());
                }
            }
        }
        if (form != null && ("FORM".equals(s.callType()) || s.formRef() != null)) {
            for (ElementFact f : elements.fieldsOf(form)) {
                addParam(c, f.getNameAttr(), "FORM", f.getElementId(), null);
            }
        }
        if (url != null) {
            for (JsDataParams.Param p : JsDataParams.queryParams(url)) {
                addParam(c, p.name(), p.valueSource(), null, p.constValue());
            }
        }
        return c;
    }

    private static ApiCallFact baseCall(ScreenFact screen, String type, String purpose, String method, String expr,
                                        String url, Long eventId, String file, Integer line, LongSupplier ids) {
        ApiCallFact c = new ApiCallFact();
        c.setCallId(ids.getAsLong());
        c.setScreenId(screen.getScreenId());
        c.setEventId(eventId);
        c.setCallType(type);
        c.setPurpose(purpose);
        c.setHttpMethod(method);
        // masked context-path expressions leave blanks inside the literal
        c.setUrlExpr(Texts.cut(expr == null ? null : expr.replaceAll("\\s{2,}", " ").trim(), 2000));
        c.setRawUrl(url == null ? null : url.strip());
        c.setFilePath(file);
        c.setLineNo(line);
        return c;
    }

    private static void addParam(ApiCallFact c, String name, String source, Long elementId, String constValue) {
        if (name == null || name.isBlank() || c.getParams().stream().anyMatch(p -> p.getParamName().equals(name))) {
            return;
        }
        ParamBindingFact p = new ParamBindingFact();
        p.setCallId(c.getCallId());
        p.setParamSeq(c.getParams().size() + 1);
        p.setParamName(Texts.cut(name, 200));
        p.setValueSource(source);
        p.setElementId(elementId);
        p.setConstValue(Texts.cut(constValue, 1000));
        c.getParams().add(p);
    }

    private static EventFact event(ScreenFact screen, ElementFact owner, ElementFact el, String type, String bind,
                                   String handler, String file, Integer line, LongSupplier ids) {
        EventFact e = new EventFact();
        e.setEventId(ids.getAsLong());
        e.setScreenId(screen.getScreenId());
        e.setElementId(el == null ? null : el.getElementId());
        e.setEventType(type);
        e.setBindType(bind);
        e.setHandlerName(Texts.cut(handler, 300));
        e.setHandlerFile(Texts.cut(file, 1000));
        e.setHandlerLine(line);
        return e;
    }

    private static String attrEventType(String attr, String value, Element el) {
        return switch (attr) {
            case "onclick", "ondblclick" -> "CLICK";
            case "onsubmit" -> "SUBMIT";
            case "onchange", "oninput" -> "CHANGE";
            case "onkeyup", "onkeydown", "onkeypress" -> value.contains("13") || value.contains("Enter") ? "ENTER" : "CUSTOM";
            case "onload" -> el.normalName().equals("body") ? "LOAD" : null;
            default -> null;
        };
    }

    private JsUnit jsFile(String src, ScreenFact screen, FrontendConfig config, FrontendInventory inv, IssueCollector issues) {
        if (src.matches("(?i)^(https?:)?//.*") || src.contains("_E_") && src.replace("_E_", "").isBlank()) {
            return null;
        }
        String path = src.replaceAll("[?#].*$", "").replaceAll("_E_+", "").trim();
        Path webRoot = config.getWebRoot();
        Path file;
        if (path.startsWith("/")) {
            file = webRoot.resolve(path.substring(1)).normalize();
            if (!Files.isRegularFile(file)) {
                // context path left in the literal: try without the first segment
                String rest = path.indexOf('/', 1) > 0 ? path.substring(path.indexOf('/', 1) + 1) : path.substring(1);
                file = webRoot.resolve(rest).normalize();
            }
        } else {
            Path base = screen.getFile().getParent();
            file = base.resolve(path).normalize();
            if (!Files.isRegularFile(file)) {
                file = webRoot.resolve(path).normalize();
            }
        }
        String rel = webRoot.relativize(file).toString().replace('\\', '/');
        if (FrontendGlobs.any(libraryExcludes, rel) || FrontendGlobs.any(libraryExcludes, "/" + rel)) {
            return null;
        }
        if (!Files.isRegularFile(file)) {
            issues.warn(ErrorCode.FE_002, "script 대상 파일 없음: " + src, screen.getFilePath(), null, screen.getScreenKey());
            return null;
        }
        Path f = file;
        return jsFiles.computeIfAbsent(f, k -> {
            JsUnit u = js.analyze(inv.rel(k), inv.read(k, issues), null, 1);
            if (!u.parsed()) {
                issues.warn(ErrorCode.FE_001, "JS 파일 파싱 실패, 정규식 보조 추출", inv.rel(k), null, null);
            }
            return u;
        });
    }

    /** Include path → web path ("/WEB-INF/jsp/cocm/inc/IncDeptTree.jsp"). */
    static String resolveInclude(String path, String fromWebPath) {
        if (path == null || path.isBlank() || path.contains("_E_")) {
            return null;
        }
        String p = path.replaceAll("[?#].*$", "").trim();
        if (p.startsWith("/")) {
            return FrontendGlobs.cleanPath(p);
        }
        if (fromWebPath == null) {
            return null;
        }
        String dir = fromWebPath.substring(0, fromWebPath.lastIndexOf('/') + 1);
        return FrontendGlobs.cleanPath(dir + p);
    }

    private static boolean isUrl(String v) {
        String t = v == null ? "" : v.trim();
        return !t.isEmpty() && !t.startsWith("#") && !t.toLowerCase(Locale.ROOT).startsWith("javascript:")
                && !t.toLowerCase(Locale.ROOT).startsWith("mailto:") && !t.matches("(?i)^https?://.*") && !t.matches("_E_+");
    }

    private static String screenName(Document doc) {
        String t = JspElementExtractor.clean(doc.title());
        if (t != null) {
            return t;
        }
        Element h = doc.selectFirst("h1, h2, h3, .tit, .title, .page-title");
        return h == null ? null : JspElementExtractor.clean(h.text());
    }

    private static String stripSlash(String p) {
        String s = p == null ? "" : p;
        while (s.startsWith("/")) {
            s = s.substring(1);
        }
        return s;
    }

    private static List<String> invokes(JsFunction f) {
        return f.invokes().stream().map(JsFunction.Invoke::callee).toList();
    }

    private static List<JsCallSite> siteList(JsFunction f) {
        return f.sites();
    }

    private static int indexOfIgnoreCase(String text, String needle, int from) {
        int n = needle.length();
        for (int i = Math.max(0, from); i + n <= text.length(); i++) {
            if (text.regionMatches(true, i, needle, 0, n)) {
                return i;
            }
        }
        return -1;
    }
}
