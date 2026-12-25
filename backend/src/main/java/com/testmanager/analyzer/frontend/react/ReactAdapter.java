package com.testmanager.analyzer.frontend.react;

import static com.testmanager.analyzer.frontend.react.FactJsonReader.b;
import static com.testmanager.analyzer.frontend.react.FactJsonReader.i;
import static com.testmanager.analyzer.frontend.react.FactJsonReader.list;
import static com.testmanager.analyzer.frontend.react.FactJsonReader.s;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;
import java.util.regex.Pattern;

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
import com.testmanager.analyzer.frontend.jsp.ScreenTypeClassifier;
import com.testmanager.analyzer.frontend.model.ApiCallFact;
import com.testmanager.analyzer.frontend.model.ElementFact;
import com.testmanager.analyzer.frontend.model.EventFact;
import com.testmanager.analyzer.frontend.model.ParamBindingFact;
import com.testmanager.analyzer.frontend.model.ScreenFact;
import com.testmanager.analyzer.frontend.model.ScreenRelFact;
import com.testmanager.analyzer.model.IssueCollector;

/**
 * Phase-2 adapter: React + TypeScript + Vite (design 6). The TypeScript side (fe-extract.js) does
 * the parsing once per RUN; this class turns its records into the common model. Screens are route
 * pages and modal components; the menu entry URL is matched against ROUTE_PATH while linking.
 */
public class ReactAdapter implements FrontendAdapter {

    private static final Pattern VITE = Pattern.compile("vite\\.config\\.(ts|js|mts|mjs)$");

    private final AnalyzerProperties.Frontend settings;
    private final List<Pattern> commonPaths;
    private Path projectRoot;
    private String projectRel = "";
    /** FrontendConfig extra key: legacy menu URL → route path, from the app's legacyPaths tables. */
    public static final String ROUTE_ALIASES = "routeAliases";
    /** FrontendConfig extra key: URL strings of the sources (records url, file, line), for the unused guess. */
    public static final String URL_REFS = "urlRefs";
    /** Extra of the config: [{screen, file, role, depth}] with paths from the source root (change impact). */
    public static final String SCREEN_FILES = "screenFiles";

    private FactJsonReader.Facts facts = FactJsonReader.Facts.empty();

    public ReactAdapter(AnalyzerProperties.Frontend settings) {
        this.settings = settings;
        this.commonPaths = FrontendGlobs.compile(settings.getCommonPaths());
    }

    @Override
    public String techType() {
        return "REACT";
    }

    @Override
    public boolean supports(FrontendInventory inv) {
        return project(inv) != null && !inv.tsFiles().isEmpty();
    }

    private Path project(FrontendInventory inv) {
        for (Path c : inv.configFiles()) {
            if (VITE.matcher(c.getFileName().toString()).find()) {
                return c.getParent();
            }
        }
        for (Path c : inv.configFiles()) {
            if (c.getFileName().toString().equals("package.json")) {
                String text = inv.read(c, null);
                if (text.contains("\"react\"")) {
                    return c.getParent();
                }
            }
        }
        return null;
    }

    @Override
    public FrontendConfig readConfig(FrontendInventory inv, IssueCollector issues) {
        FrontendConfig c = new FrontendConfig();
        c.setTechType("REACT");
        c.getContextPaths().addAll(settings.getContextPaths());
        projectRoot = project(inv);
        projectRel = inv.rel(projectRoot);
        Path work = null;
        try {
            work = Files.createTempDirectory("tm-fe-react");
            Path out = new ExtractorRunner(settings.getReact()).run(projectRoot, work, issues);
            if (out != null) {
                facts = FactJsonReader.read(out);
            }
        } catch (IOException e) {
            issues.error(ErrorCode.FE_050, "React 추출 결과 읽기 실패: " + e.getMessage(), null, null, null);
        } finally {
            deleteQuietly(work);
        }
        for (Map<String, Object> p : list(facts.config(), "proxies")) {
            if (p.get("rewrite") != null) {
                c.getRewrites().add(new FrontendConfig.UrlRewrite(s(p, "prefix"), s(p, "rewrite")));
            }
        }
        c.setViewConfigSource(facts.config().isEmpty() ? "DEFAULT" : "VITE");
        c.getExtra().put("aliases", facts.config().get("aliases"));
        c.getExtra().put(URL_REFS, new ArrayList<>(facts.urlRefs()));
        List<Map<String, Object>> used = new ArrayList<>();
        for (Map<String, Object> r : facts.screenFiles()) {
            for (Map<String, Object> f : list(r, "files")) {
                Map<String, Object> u = new LinkedHashMap<>();
                u.put("screen", prefix(s(r, "screen")));
                u.put("file", prefix(s(f, "file")));
                u.put("role", s(f, "role"));
                u.put("depth", f.get("depth"));
                used.add(u);
            }
        }
        c.getExtra().put(SCREEN_FILES, used);
        if (!facts.aliases().isEmpty()) {
            c.getExtra().put(ROUTE_ALIASES, new LinkedHashMap<>(facts.aliases())); // legacy menu URL -> route (legacyPaths)
        }
        return c;
    }

    @Override
    public List<ScreenFact> discoverScreens(FrontendInventory inv, FrontendConfig config, LongSupplier ids,
                                            IssueCollector issues) {
        List<ScreenFact> out = new ArrayList<>();
        for (Map<String, Object> r : facts.screens()) {
            String file = s(r, "file");
            ScreenFact sc = new ScreenFact();
            sc.setScreenId(ids.getAsLong());
            sc.setTechType("REACT");
            String full = projectRel.isEmpty() ? file : projectRel + "/" + file;
            sc.setFilePath(Texts.cut(full, 1000));
            sc.setWebPath(file);
            sc.setFile(projectRoot.resolve(file));
            sc.setScreenKey(Texts.cutBytes("REACT:" + full, 1000));
            sc.setScreenKeyHash(HashUtil.sha256Hex(sc.getScreenKey()));
            String rel = file.replaceFirst("^src/(pages|views|screens|features)/", "").replaceFirst("^src/", "");
            int slash = rel.lastIndexOf('/');
            sc.setFolderPath(slash < 0 ? "" : Texts.cut(rel.substring(0, slash + 1), 500));
            String name = rel.substring(slash + 1).replaceFirst("\\.[^.]+$", "");
            sc.setFileName(Texts.cut(name, 200));
            sc.setComponentName(Texts.cut(s(r, "component"), 200));
            sc.setRoutePath(Texts.cut(s(r, "route"), 1000));
            sc.setRoutePathsJson(routesJson(r));
            String base = sc.getComponentName() != null ? sc.getComponentName() : name;
            if ("MODAL".equals(s(r, "kind"))) {
                sc.setScreenType("P");
                sc.setTypeRule("OPEN_CALL");
            } else if ("LAYOUT".equals(s(r, "kind"))) {
                // the frame around every page (header, menu, logout): its own screen, flagged as layout
                sc.setLayout(true);
                sc.setTypeRule("LAYOUT");
            } else {
                ScreenTypeClassifier.Decision d = ScreenTypeClassifier.byName(base, settings.getJsp().getTypeSuffix());
                if (d == null && !base.equals(name)) {
                    d = ScreenTypeClassifier.byName(name, settings.getJsp().getTypeSuffix());
                }
                if (d != null) {
                    sc.setScreenType(d.type());
                    sc.setTypeRule(d.rule());
                }
            }
            sc.setCommon(FrontendGlobs.any(commonPaths, rel) || FrontendGlobs.any(commonPaths, file));
            try {
                sc.setContentHash(HashUtil.sha256Hex(Files.readString(sc.getFile())));
            } catch (IOException | RuntimeException e) {
                sc.setContentHash(null);
            }
            out.add(sc);
        }
        return out;
    }

    /** Every route of a screen record as a JSON array (when more than one), kept under the column's 4000 characters. */
    static String routesJson(Map<String, Object> r) {
        Object v = r.get("routes");
        if (!(v instanceof List<?> l) || l.size() < 2) {
            return null;
        }
        List<String> keep = new ArrayList<>();
        int len = 2;
        for (Object x : l) {
            String route = String.valueOf(x);
            len += route.length() + 3;
            if (len > 3900) {
                break;
            }
            keep.add(route);
        }
        return keep.size() < 2 ? null : JsonUtil.toJson(keep);
    }

    @Override
    public ScreenExtraction extract(ScreenFact screen, List<ScreenFact> all, FrontendInventory inv,
                                    FrontendConfig config, LongSupplier ids, IssueCollector issues) {
        ScreenExtraction out = ScreenExtraction.empty();
        String file = screen.getWebPath();
        Map<String, ElementFact> byKey = new HashMap<>();
        Map<String, Integer> keys = new HashMap<>();
        for (Map<String, Object> r : facts.elements()) {
            if (!file.equals(s(r, "screen"))) {
                continue;
            }
            ElementFact e = new ElementFact();
            e.setElementId(ids.getAsLong());
            e.setScreenId(screen.getScreenId());
            e.setElementType(s(r, "type"));
            e.setTagName(Texts.cut(s(r, "tag"), 100));
            e.setHtmlId(Texts.cut(s(r, "id"), 200));
            e.setNameAttr(Texts.cut(s(r, "name"), 200));
            e.setTestId(Texts.cut(s(r, "testId"), 200));
            e.setInputType(Texts.cut(s(r, "inputType"), 30));
            e.setLabelText(Texts.cut(s(r, "label"), 300));
            e.setDisplayText(Texts.cut(s(r, "text"), 300));
            e.setRequired(b(r, "required"));
            e.setConditional(b(r, "conditional"));
            e.setComponentPath(Texts.cut(s(r, "componentPath"), 1000));
            e.setFilePath(Texts.cut(prefix(s(r, "file")), 1000));
            e.setLineNo(i(r, "line"));
            String id = e.getTestId() != null ? "[data-testid=" + e.getTestId() + "]" : e.getHtmlId() != null ? "#" + e.getHtmlId()
                    : e.getNameAttr() != null ? "[name=" + e.getNameAttr() + "]" : e.getDisplayText() != null
                    ? ":text(" + Texts.cut(e.getDisplayText(), 60) + ")" : ":line(" + e.getLineNo() + ")";
            String key = (e.getComponentPath() == null ? "" : e.getComponentPath() + ">") + e.getTagName() + id;
            int n = keys.merge(key, 1, Integer::sum);
            e.setElementKey(Texts.cut(n == 1 ? key : key + ":nth(" + n + ")", 500));
            locators(e);
            if (e.getHtmlId() == null && e.getNameAttr() == null && e.getTestId() == null
                    && List.of("INPUT", "SELECT", "TEXTAREA", "CHECK", "RADIO", "FILE", "BUTTON").contains(e.getElementType())
                    && e.getDisplayText() == null) {
                issues.info(ErrorCode.FE_040, "식별 속성 없는 " + e.getElementType() + " 요소", e.getFilePath(), e.getLineNo(), e.getElementKey());
            }
            out.elements().add(e);
            byKey.put(s(r, "key"), e);
        }
        Map<String, EventFact> events = new HashMap<>();
        for (Map<String, Object> r : facts.events()) {
            if (!file.equals(s(r, "screen"))) {
                continue;
            }
            EventFact ev = new EventFact();
            ev.setEventId(ids.getAsLong());
            ev.setScreenId(screen.getScreenId());
            ElementFact el = s(r, "element") == null ? null : byKey.get(s(r, "element"));
            ev.setElementId(el == null ? null : el.getElementId());
            ev.setEventType(s(r, "eventType"));
            ev.setBindType(s(r, "bindType"));
            ev.setHandlerName(Texts.cut(s(r, "handler"), 300));
            ev.setHandlerFile(Texts.cut(prefix(s(r, "file")), 1000));
            ev.setHandlerLine(i(r, "line"));
            Object chain = r.get("chain");
            ev.setCallChainJson(chain == null ? null : JsonUtil.toJson(chain));
            out.events().add(ev);
            events.put(s(r, "key"), ev);
        }
        for (Map<String, Object> r : facts.calls()) {
            if (!file.equals(s(r, "screen"))) {
                continue;
            }
            ApiCallFact c = new ApiCallFact();
            c.setCallId(ids.getAsLong());
            c.setScreenId(screen.getScreenId());
            EventFact ev = s(r, "event") == null ? null : events.get(s(r, "event"));
            c.setEventId(ev == null ? null : ev.getEventId());
            c.setCallType(s(r, "callType"));
            c.setPurpose(s(r, "purpose") == null ? "DATA" : s(r, "purpose"));
            c.setHttpMethod(s(r, "method"));
            c.setUrlExpr(Texts.cut(s(r, "urlExpr"), 2000));
            c.setRawUrl(s(r, "url"));
            c.setWrapperName(Texts.cut(s(r, "wrapper"), 200));
            c.setFilePath(Texts.cut(prefix(s(r, "file")), 1000));
            c.setLineNo(i(r, "line"));
            c.setOnLoad(b(r, "load"));
            Map<String, Boolean> seen = new LinkedHashMap<>();
            for (Map<String, Object> p : list(r, "params")) {
                String name = s(p, "name");
                if (name == null || seen.put(name, true) != null) {
                    continue;
                }
                ParamBindingFact pb = new ParamBindingFact();
                pb.setCallId(c.getCallId());
                pb.setParamSeq(c.getParams().size() + 1);
                pb.setParamName(Texts.cut(name, 200));
                pb.setValueSource(s(p, "source") == null ? "UNKNOWN" : s(p, "source"));
                pb.setConstValue(Texts.cut(s(p, "value"), 1000));
                pb.setTsType(Texts.cut(s(p, "tsType"), 300));
                ElementFact el = out.elements().stream().filter(x -> name.equals(x.getNameAttr())).findFirst().orElse(null);
                if (el != null) {
                    pb.setElementId(el.getElementId());
                    pb.setValueSource("ELEMENT");
                }
                c.getParams().add(pb);
            }
            out.calls().add(c);
        }
        for (Map<String, Object> r : facts.rels()) {
            if (!file.equals(s(r, "from"))) {
                continue;
            }
            ScreenRelFact rel = new ScreenRelFact();
            rel.setRelId(ids.getAsLong());
            rel.setFromScreenId(screen.getScreenId());
            rel.setRelType(s(r, "relType"));
            rel.setFilePath(screen.getFilePath());
            rel.setLineNo(i(r, "line"));
            ElementFact el = s(r, "element") == null ? null : byKey.get(s(r, "element"));
            rel.setTriggerElementId(el == null ? null : el.getElementId());
            String to = s(r, "to");
            if (to != null) {
                ScreenFact target = all.stream().filter(x -> to.equals(x.getWebPath())).findFirst().orElse(null);
                rel.setTargetRef(to);
                if (target != null) {
                    rel.setToScreenId(target.getScreenId());
                    rel.setResolveStatus("RESOLVED");
                    rel.setConfidence("HIGH");
                }
            } else {
                rel.setToUrl(Texts.cut(s(r, "toRoute"), 1000));
            }
            out.rels().add(rel);
        }
        screen.setScreenName(Texts.cut(screen.getComponentName(), 300));
        screen.setElementCount(out.elements().size());
        screen.setApiCallCount(out.calls().size());
        screen.setParseStatus("OK");
        return out;
    }

    private String prefix(String file) {
        return file == null ? null : projectRel.isEmpty() ? file : projectRel + "/" + file;
    }

    /** React order (design 6.6): test id, role + name, label, name attribute, text. */
    private static void locators(ElementFact e) {
        List<Map<String, Object>> c = new ArrayList<>();
        int pen = e.isConditional() ? 10 : 0;
        if (e.getTestId() != null) {
            c.add(cand("getByTestId('" + q(e.getTestId()) + "')", 100 - pen, "TEST_ID"));
        }
        String role = switch (e.getElementType()) {
            case "BUTTON" -> "button";
            case "LINK" -> "link";
            case "CHECK" -> "checkbox";
            case "RADIO" -> "radio";
            case "SELECT" -> "combobox";
            case "INPUT", "TEXTAREA" -> "textbox";
            default -> null;
        };
        String accName = e.getDisplayText() != null ? e.getDisplayText() : e.getLabelText();
        if (role != null && accName != null) {
            c.add(cand("getByRole('" + role + "', { name: '" + q(accName) + "' })", 85 - pen, "ROLE"));
        }
        if (e.getLabelText() != null && !List.of("BUTTON", "LINK").contains(e.getElementType())) {
            c.add(cand("getByLabel('" + q(e.getLabelText()) + "')", 80 - pen, "LABEL"));
        }
        if (e.getNameAttr() != null) {
            c.add(cand("[name=\"" + e.getNameAttr() + "\"]", 70 - pen, "NAME"));
        }
        if (e.getHtmlId() != null) {
            c.add(cand("#" + e.getHtmlId(), 60 - pen, "ID"));
        }
        if (e.getDisplayText() != null) {
            c.add(cand("getByText('" + q(e.getDisplayText()) + "')", 50 - pen, "TEXT"));
        }
        if (!c.isEmpty()) {
            e.setLocator(Texts.cut((String) c.get(0).get("locator"), 1000));
            e.setLocatorCandidatesJson(JsonUtil.toJson(c));
        }
    }

    private static Map<String, Object> cand(String loc, int score, String kind) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("locator", loc);
        m.put("score", score);
        m.put("kind", kind);
        return m;
    }

    private static String q(String s) {
        return s.replace("\\", "\\\\").replace("'", "\\'");
    }

    private static void deleteQuietly(Path dir) {
        if (dir == null) {
            return;
        }
        try (java.util.stream.Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(java.util.Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        } catch (IOException e) {
            // temporary files only
        }
    }
}
