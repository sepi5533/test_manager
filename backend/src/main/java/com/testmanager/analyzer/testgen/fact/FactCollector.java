package com.testmanager.analyzer.testgen.fact;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.testgen.persist.TestGenFactMapper;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.userflow.SnapshotStore;
import com.testmanager.analyzer.userflow.UserFlowService;
import com.testmanager.analyzer.userflow.UserFlowStructureMapper;
import com.testmanager.analyzer.userflow.model.UfHeader;
import com.testmanager.analyzer.userflow.persist.UserFlowMapper;

/**
 * G0: reads the confirmed snapshot and the analysis facts it was built from (step4 5.1). Read only.
 * When the base RUN is gone only the snapshot itself is used and the result says so (W6).
 */
@Component
public class FactCollector {

    static final int MAX_TYPE_DEPTH = 4;
    private final UserFlowMapper uf;
    private final TestGenFactMapper facts;
    private final ColumnMetaLoader columnMeta;
    private final MessageLabels labels;
    private final com.testmanager.analyzer.userflow.MenuTitles menuTitles;
    private final AnalyzerProperties.Hitl hitl;

    public FactCollector(UserFlowMapper uf, TestGenFactMapper facts) {
        this(uf, facts, null, null, null, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public FactCollector(UserFlowMapper uf, TestGenFactMapper facts, ColumnMetaLoader columnMeta, MessageLabels labels,
                         com.testmanager.analyzer.userflow.MenuTitles menuTitles, AnalyzerProperties props) {
        this.uf = uf;
        this.facts = facts;
        this.columnMeta = columnMeta;
        this.labels = labels;
        this.menuTitles = menuTitles;
        this.hitl = props == null ? null : props.getHitl();
    }

    /**
     * The confirmed steps carry method IDs of the deleted RUN: point them at the same methods (by signature) of the
     * latest RUN, otherwise no method source is found and every condition in the code is missed.
     */
    static void relinkMethods(TestGenFacts f, List<Map<String, Object>> stepRows, List<Map<String, Object>> latest) {
        Map<String, Long> byKey = new java.util.HashMap<>();
        latest.forEach(m -> byKey.put((String) m.get("stepKey"), l(m.get("methodId"))));
        int missing = 0;
        for (int i = 0; i < f.getSteps().size(); i++) {
            TestGenFacts.Step s = f.getSteps().get(i);
            if (s.methodId() == null) {
                continue;
            }
            Long id = byKey.get((String) stepRows.get(i).get("stepKey"));
            if (id == null) {
                missing++;
            }
            f.getSteps().set(i, s.withMethodId(id));
        }
        if (missing > 0) {
            f.getWarnings().add("W6:확정 단계 " + missing + "개의 메서드가 최신 분석에 없어 그 소스의 조건은 반영하지 못함 — 흐름 재확정 권장");
        }
    }

    /** Every step method is judged, also those past the snippet limit; their source is not kept in the facts. */
    private void loadValueReaders(TestGenFacts f) {
        Set<Long> rest = new LinkedHashSet<>();
        for (TestGenFacts.Step s : f.getSteps()) {
            if (s.methodId() != null && s.sqlKey() == null && !s.external()) {
                rest.add(s.methodId());
            }
        }
        f.getSnippets().forEach((id, code) -> {
            if (rest.remove(id) && ValueReaders.is(code)) {
                f.getValueReaders().add(id);
            }
        });
        List<Long> ids = new ArrayList<>(rest);
        for (int i = 0; i < ids.size(); i += 500) {
            for (Map<String, Object> m : facts.selectMethodSnippets(ids.subList(i, Math.min(ids.size(), i + 500)))) {
                if (ValueReaders.is((String) m.get("codeSnippet"))) {
                    f.getValueReaders().add(l(m.get("methodId")));
                }
            }
        }
    }

    public TestGenFacts collect(long uflowId) {
        UfHeader h = uf.findHeader(uflowId);
        if (h == null || "DRAFT".equals(h.getStatus())) {
            throw new AnalyzerException(ErrorCode.TGEN_002, "확정 흐름 없음: " + uflowId);
        }
        TestGenFacts f = new TestGenFacts();
        f.setHeader(h);
        f.setEntryType(h.getEntryType());
        f.setHttpMethod(h.getHttpMethod());
        f.setUrlPath(h.getUrlPath());
        List<Map<String, Object>> stepRows = uf.selectSteps(uflowId);
        for (Map<String, Object> s : stepRows) {
            Map<String, Object> origin = JsonUtil.toMap((String) s.get("originJson"));
            List<String> tables = new ArrayList<>();
            for (Object t : JsonUtil.toList((String) s.get("tablesJson"))) {
                tables.add(String.valueOf(t).toUpperCase(Locale.ROOT));
            }
            String desc = (String) s.get("userDesc");
            f.getSteps().add(new TestGenFacts.Step(i(s.get("stepSeq")), i(s.get("originSeq")), (String) s.get("stepPathHash"),
                    s.get("parentStepSeq") == null ? null : i(s.get("parentStepSeq")), i(s.get("callDepth")),
                    s.get("methodId") == null ? null : l(s.get("methodId")), (String) s.get("className"),
                    (String) s.get("methodName"), (String) s.get("stepType"), (String) s.get("callKind"),
                    (String) s.get("sqlKey"), (String) s.get("sqlType"), tables, (String) s.get("userBizTerm"),
                    desc == null || desc.isBlank() ? null : desc, "Y".equals(s.get("isVerifyPoint")),
                    (String) s.get("verifyNote"), s.get("phaseNo") == null ? null : i(s.get("phaseNo")),
                    origin.get("stepName") == null ? null : String.valueOf(origin.get("stepName"))));
        }
        for (Map<String, Object> p : uf.selectPhases(uflowId)) {
            f.getPhases().add(new TestGenFacts.Phase(i(p.get("phaseNo")), (String) p.get("phaseName"), (String) p.get("phaseDesc"),
                    i(p.get("fromSeq")), i(p.get("toSeq"))));
        }

        if (h.getMermaidText() != null) {
            SnapshotStore.State st = new SnapshotStore(uf).read(h);
            f.setStructure(UserFlowStructureMapper.toStructure(UserFlowService.meta(h), st.rows(), st.phases()));
            if (hitl != null) {
                f.setMermaidMaxDepth(hitl.getMermaidMaxDepth());
                f.setMermaidMaxSteps(hitl.getMermaidMaxSteps());
            }
        }

        Map<String, Object> flow = facts.findAnalysisFlow(h.getBaseFlowId());
        if (flow == null) {
            // the RUN the flow was confirmed on was deleted by a re-analysis: read the facts (SQL, parameters, DTO fields,
            // screens) from the latest analysis of the same flow key, as the flow list carries the confirmation over
            flow = facts.findLatestAnalysisFlow(h.getProjectCode(), h.getFlowKeyHash());
            if (flow == null) {
                f.getWarnings().add("W6:기준 RUN의 분석 흐름이 없음 — 스냅샷 정보만으로 생성(파라미터·SQL 구조 LOW)");
                return f;
            }
            f.getWarnings().add("W6:확정 기준 RUN #" + h.getBaseRunId() + "의 분석이 없어 최신 분석 RUN #" + l(flow.get("runId"))
                    + "의 소스 정보로 생성");
            relinkMethods(f, stepRows, facts.selectStepMethods(l(flow.get("flowId"))));
        }
        long runId = l(flow.get("runId"));
        f.setFactRunId(runId);
        f.setFactFlowId(l(flow.get("flowId")));
        Long entry = flow.get("entryMethodId") == null ? null : l(flow.get("entryMethodId"));
        f.setEntryMethodId(entry);
        if (entry != null) {
            Map<String, Object> m = facts.findMethod(entry);
            if (m != null) {
                f.setEntryClassFqn((String) m.get("classFqn"));
                f.setEntryMethodName((String) m.get("methodName"));
                f.setReturnType((String) m.get("returnType"));
                if (f.getHttpMethod() == null) {
                    f.setHttpMethod((String) m.get("httpMethod"));
                }
                if (f.getUrlPath() == null) {
                    f.setUrlPath((String) m.get("urlPath"));
                }
            }
            for (Map<String, Object> p : facts.selectParams(entry)) {
                f.getParams().add(new TestGenFacts.Param(i(p.get("paramSeq")), (String) p.get("paramName"),
                        (String) p.get("paramType"), (String) p.get("paramTypeFqn"), (String) p.get("inputSource"),
                        (String) p.get("sourceName"), "Y".equals(p.get("requiredYn")), annotations((String) p.get("annotationsJson"))));
            }
            resolveTypeVariables(f, runId, m == null ? null : (String) m.get("filePath"));
        }
        loadTypeFields(f, runId);

        Set<String> keys = new LinkedHashSet<>();
        Set<Long> methodIds = new LinkedHashSet<>();
        if (entry != null) {
            methodIds.add(entry);
        }
        Set<String> tables = new LinkedHashSet<>();
        for (TestGenFacts.Step s : f.getSteps()) {
            if (s.sqlKey() != null) {
                keys.add(s.sqlKey());
            }
            if (s.methodId() != null && methodIds.size() < 40) {
                methodIds.add(s.methodId());
            }
            tables.addAll(s.tables());
        }
        if (!keys.isEmpty()) {
            for (Map<String, Object> q : facts.selectSqls(runId, keys)) {
                f.getSqls().put((String) q.get("sqlKey"), new TestGenFacts.Sql((String) q.get("sqlKey"), (String) q.get("stmtType"),
                        (String) q.get("staticSql"), "Y".equals(q.get("dynamicYn")), "Y".equals(q.get("hasDollarYn")),
                        (String) q.get("dynamicTagsJson"), (String) q.get("templateSql")));
            }
        }
        if (!methodIds.isEmpty()) {
            for (Map<String, Object> m : facts.selectMethodSnippets(methodIds)) {
                if (m.get("codeSnippet") != null) {
                    f.getSnippets().put(l(m.get("methodId")), (String) m.get("codeSnippet"));
                }
            }
        }
        loadValueReaders(f);
        if (entry != null) {
            loadUi(f, runId, entry, h.getProjectCode());
        }
        if (!tables.isEmpty()) {
            Set<String> upper = new LinkedHashSet<>(tables);
            tables.stream().filter(java.util.Objects::nonNull).forEach(t -> upper.add(t.toUpperCase(Locale.ROOT)));
            if (columnMeta != null) {
                String w = columnMeta.ensure(h.getProjectCode(), upper);
                if (w != null) {
                    f.getWarnings().add(w);
                }
            }
            for (Map<String, Object> c : facts.selectColumnMeta(h.getProjectCode(), upper)) {
                String t = (String) c.get("tableName");
                f.getColumnMeta().computeIfAbsent(t, k -> new ArrayList<>()).add(new TestGenFacts.ColumnMeta(t,
                        (String) c.get("columnName"), (String) c.get("dataType"),
                        c.get("dataLength") == null ? null : i(c.get("dataLength")), !"N".equals(c.get("nullable")),
                        c.get("pkPosition") == null ? null : i(c.get("pkPosition")), (String) c.get("comments")));
            }
        }
        return f;
    }

    /**
     * Inherited entry methods of a generic base controller ({@code delete(@ModelAttribute T entity)}): the type variable
     * is replaced by the type argument of the concrete controller's extends clause, read from the sources of the RUN.
     */
    private void resolveTypeVariables(TestGenFacts f, long runId, String methodFile) {
        String cls = f.getEntryClassFqn();
        if (cls == null || methodFile == null
                || f.getParams().stream().noneMatch(p -> GenericTypes.isTypeVariable(p.typeFqn() != null ? p.typeFqn() : p.type()))) {
            return;
        }
        String simple = cls.substring(cls.lastIndexOf('.') + 1);
        String classFile = facts.findClassFile(runId, cls, simple);
        String root = facts.findRunSourcePath(runId);
        if (classFile == null || root == null || classFile.equals(methodFile)) {
            return; // not inherited, or the concrete class has no file of its own
        }
        String sub = readSource(root, classFile);
        String base = readSource(root, methodFile);
        for (int k = 0; k < f.getParams().size(); k++) {
            TestGenFacts.Param p = f.getParams().get(k);
            String var = p.typeFqn() != null ? p.typeFqn() : p.type();
            if (!GenericTypes.isTypeVariable(var)) {
                continue;
            }
            String fqn = GenericTypes.resolve(sub, base, var);
            if (fqn == null) {
                f.getWarnings().add("W6:제네릭 파라미터 " + p.name() + "(" + var + ")의 실제 타입을 소스에서 찾지 못함 — 입력 파라미터 없음");
                continue;
            }
            String simpleType = fqn.substring(fqn.lastIndexOf('.') + 1);
            f.getParams().set(k, new TestGenFacts.Param(p.seq(), p.name(), simpleType, fqn, p.inputSource(), p.sourceName(), p.required(),
                    p.annotations()));
            f.getWarnings().add("W6:상속 메서드의 제네릭 파라미터 " + p.name() + "(" + var + ") → " + simpleType + " (" + simple + " 선언에서 해석)");
        }
    }

    private static String readSource(String root, String file) {
        try {
            java.nio.file.Path p = java.nio.file.Path.of(root).resolve(file);
            return java.nio.file.Files.isRegularFile(p) ? java.nio.file.Files.readString(p, java.nio.charset.StandardCharsets.UTF_8) : null;
        } catch (java.io.IOException | RuntimeException e) {
            try {
                return java.nio.file.Files.readString(java.nio.file.Path.of(root).resolve(file), java.nio.charset.Charset.forName("MS949"));
            } catch (java.io.IOException | RuntimeException e2) {
                return null;
            }
        }
    }

    /** DTO fields reachable from the entry parameters, depth ≤ 4 (5.2.1). */
    private void loadTypeFields(TestGenFacts f, long runId) {
        Set<String> pending = new LinkedHashSet<>();
        for (TestGenFacts.Param p : f.getParams()) {
            if (p.typeFqn() != null && p.typeFqn().contains(".") && !p.typeFqn().startsWith("java.")) {
                pending.add(p.typeFqn());
            }
        }
        boolean any = false;
        Map<String, String> superOf = new java.util.HashMap<>();
        for (int depth = 0; depth < MAX_TYPE_DEPTH && !pending.isEmpty(); depth++) {
            List<Map<String, Object>> rows = facts.selectTypeFields(runId, pending);
            Set<String> next = new LinkedHashSet<>();
            for (Map<String, Object> r : rows) {
                any = true;
                String t = (String) r.get("typeFqn");
                TestGenFacts.Field fld = new TestGenFacts.Field(t, i(r.get("fieldSeq")), (String) r.get("fieldName"),
                        (String) r.get("jsonName"), (String) r.get("fieldType"), (String) r.get("fieldTypeFqn"),
                        "Y".equals(r.get("collectionYn")), (String) r.get("elementTypeFqn"),
                        annotations((String) r.get("annotationsJson")), (String) r.get("commentText"));
                f.getTypeFields().computeIfAbsent(t, k -> new ArrayList<>()).add(fld);
                if (r.get("superFqn") instanceof String sup && !sup.isBlank()) {
                    superOf.putIfAbsent(t, sup);
                }
                for (String cand : new String[] {fld.typeFqn2(), fld.elementTypeFqn(), (String) r.get("superFqn")}) {
                    if (cand != null && cand.contains(".") && !cand.startsWith("java.") && !f.getTypeFields().containsKey(cand)) {
                        next.add(cand);
                    }
                }
            }
            pending.forEach(p -> f.getTypeFields().putIfAbsent(p, new ArrayList<>()));
            next.removeAll(f.getTypeFields().keySet());
            pending = next;
        }
        mergeInherited(f.getTypeFields(), superOf);
        f.setTypeFieldFacts(any);
    }

    /**
     * Inherited fields: Spring binds request parameters to superclass setters too (cpms VO extends
     * CommonVO: sortSn, useAt, ...), so each type gets its superclasses' fields after its own (still
     * carrying the declaring type), a field name the subclass declares again is kept once.
     */
    public static void mergeInherited(Map<String, List<TestGenFacts.Field>> typeFields, Map<String, String> superOf) {
        for (String t : new ArrayList<>(superOf.keySet())) {
            List<TestGenFacts.Field> own = typeFields.get(t);
            if (own == null) {
                continue;
            }
            Set<String> names = new java.util.HashSet<>();
            own.forEach(x -> names.add(x.name()));
            Set<String> seen = new java.util.HashSet<>(Set.of(t));
            for (String s = superOf.get(t); s != null && seen.add(s); s = superOf.get(s)) {
                for (TestGenFacts.Field x : typeFields.getOrDefault(s, List.of())) {
                    if (names.add(x.name())) {
                        own.add(x); // keeps the declaring type: ParamSchemaBuilder treats it as inherited
                    }
                }
            }
        }
    }

    private void loadUi(TestGenFacts f, long runId, long entry, String projectCode) {
        Map<String, Object> link = null;
        if (com.testmanager.analyzer.system.runset.AnalysisProfile.hasScreens(facts.findSystemType(projectCode))) {
            link = facts.findScreenLink(runId, entry, projectCode);
            f.setScreenLink(link == null ? null : (String) link.get("status"));
        } else {
            f.setScreenLink("NO_SCREEN");
        }
        List<Long> runIds = new ArrayList<>();
        runIds.add(runId);
        Long fe = facts.findLinkedFrontendRun(runId);
        if (fe != null) {
            runIds.add(fe);
        }
        if (link != null && "LINKED".equals(link.get("status"))) {
            try {
                f.setScreenEvidence(evidence(link, runId, fe, projectCode, f.getUrlPath(), entry));
            } catch (RuntimeException e) {
                f.getWarnings().add("W3:화면 연결 근거 읽기 실패 — " + e.getMessage());
            }
        }
        List<Map<String, Object>> programs = facts.selectMenuPrograms(runIds, entry);
        Set<String> confirmed = new LinkedHashSet<>(facts.selectActiveMappings(projectCode, "MENU_PROGRAM"));
        Map<String, Map<String, Object>> byMenu = new LinkedHashMap<>();
        for (Map<String, Object> p : programs) {
            byMenu.putIfAbsent((String) p.get("menuId"), p);
        }
        Map<String, String> entryScreen = new LinkedHashMap<>();
        if (!byMenu.isEmpty()) {
            for (Map<String, Object> s : facts.selectMenuEntryScreens(runIds, byMenu.keySet())) {
                entryScreen.putIfAbsent((String) s.get("menuId"), (String) s.get("screenKey"));
            }
        }
        List<TestGenFacts.Menu> menus = new ArrayList<>();
        for (Map<String, Object> p : byMenu.values()) {
            String id = (String) p.get("menuId");
            menus.add(new TestGenFacts.Menu(id, menuPath(p), (String) p.get("roleType"), entryScreen.get(id),
                    confirmed.stream().anyMatch(k -> k.contains(id))));
        }
        // an API shared by many screens is linked to all their menus: the menu whose route is the request's own address comes
        // first (/api/v1/approvals/{id} → /approvals); menus without a route keep their order
        Map<String, Integer> fit = new LinkedHashMap<>();
        byMenu.forEach((id, p) -> fit.put(id, ScreenRoutes.score(f.getUrlPath(), (String) p.get("openRoute"))));
        menus.sort(Comparator.comparing((TestGenFacts.Menu m) -> !m.confirmed()).thenComparing(m -> roleRank(m.roleType()))
                .thenComparing(m -> -fit.get(m.menuId())));
        f.setMenus(menus);

        List<Map<String, Object>> calls = facts.selectApiCalls(runIds, entry);
        if (calls.isEmpty()) {
            return;
        }
        List<Long> callIds = calls.stream().map(c -> l(c.get("callId"))).toList();
        Map<Long, Map<String, TestGenFacts.Binding>> bindings = new LinkedHashMap<>();
        for (Map<String, Object> b : facts.selectCallBindings(callIds)) {
            String name = (String) b.get("paramName");
            if (name == null || "UNKNOWN".equals(b.get("valueSource")) && b.get("elementId") == null) {
                continue;
            }
            bindings.computeIfAbsent(l(b.get("callId")), k -> new LinkedHashMap<>()).putIfAbsent(name,
                    new TestGenFacts.Binding(name, (String) b.get("valueSource"), (String) b.get("constValue"),
                            (String) b.get("backendParamPath"), b.get("elementId") == null ? null : l(b.get("elementId")),
                            (String) b.get("elementKey"), (String) b.get("elementType"), (String) b.get("inputType"),
                            (String) b.get("labelText"), "Y".equals(b.get("requiredYn")),
                            b.get("maxLength") == null ? null : i(b.get("maxLength")), (String) b.get("locator"),
                            strings((String) b.get("candidatesJson")), (String) b.get("screenKey")));
        }
        for (Map<String, Object> c : calls) {
            long id = l(c.get("callId"));
            f.getUiCalls().add(new TestGenFacts.UiCall(id, l(c.get("screenId")), (String) c.get("screenKey"),
                    (String) c.get("screenName"), (String) c.get("httpMethod"), (String) c.get("urlNorm"),
                    (String) c.get("triggerLocator"), strings((String) c.get("candidatesJson")), (String) c.get("triggerText"),
                    (String) c.get("triggerKey"), bindings.getOrDefault(id, Map.of()), (String) c.get("eventType"),
                    routes((String) c.get("routePath"), (String) c.get("routePaths"))));
        }
        String own = menus.isEmpty() || fit.get(menus.get(0).menuId()) == 0 ? null : menus.get(0).entryScreenKey();
        if (own != null) { // the call of the screen that menu opens is the one the steps follow
            f.getUiCalls().sort(Comparator.comparing((TestGenFacts.UiCall c) -> !own.equals(c.screenKey())));
        }
    }

    /** Same order as selectMenuPrograms. */
    private static int roleRank(String role) {
        return "ENTRY".equals(role) ? 0 : "CALL".equals(role) ? 1 : "SCREEN".equals(role) ? 2 : 3;
    }

    private static List<String> routes(String path, String pathsJson) {
        Set<String> out = new LinkedHashSet<>();
        if (path != null) {
            out.add(path);
        }
        List<String> more = strings(pathsJson);
        if (more != null) {
            out.addAll(more);
        }
        return new ArrayList<>(out);
    }

    /** Screen evidence of a LINKED entry: the trigger evidence, its screen, its button text and the menu. */
    private TestGenFacts.ScreenEvidence evidence(Map<String, Object> link, long runId, Long linkedFe, String projectCode, String urlPath,
                                                long entryMethodId) {
        Long fe = link.get("feRunId") == null ? linkedFe : l(link.get("feRunId"));
        List<String> roots = new ArrayList<>();
        for (Long r : new Long[] {link.get("beRunId") == null ? runId : l(link.get("beRunId")), fe}) {
            if (r != null) {
                String p = facts.findRunSourcePath(r);
                if (p != null && !roots.contains(p)) {
                    roots.add(p);
                }
            }
        }
        com.testmanager.analyzer.userflow.MenuTitles.Menu urlMenu = null;
        if (menuTitles != null) {
            urlMenu = menuTitles.menuForUrl(menuTitles.menuRunId(runId, projectCode), urlPath, entryMethodId);
        }
        List<Map<String, Object>> ev = new ArrayList<>();
        for (Object o : JsonUtil.toList((String) link.get("evidenceJson"))) {
            if (o instanceof Map<?, ?> m) {
                @SuppressWarnings("unchecked")
                Map<String, Object> mm = (Map<String, Object>) m;
                ev.add(mm);
            }
        }
        Long feRun = fe;
        Map<String, List<Map<String, Object>>> nav = new LinkedHashMap<>();
        String dir = urlPath == null || !urlPath.contains("/") ? null : urlPath.split(",")[0].strip();
        dir = dir == null ? null : dir.substring(0, dir.lastIndexOf('/') + 1);
        if (fe != null && dir != null && dir.length() > 1 && ev.stream().filter(e -> e.get("file") != null).count() > 1) {
            try {
                for (Map<String, Object> r : facts.selectEndpointLinksUnder(fe, dir)) {
                    List<Map<String, Object>> list = new ArrayList<>();
                    for (Object x : JsonUtil.toList((String) r.get("evidenceJson"))) {
                        if (x instanceof Map<?, ?> m) {
                            @SuppressWarnings("unchecked")
                            Map<String, Object> mm = (Map<String, Object>) m;
                            list.add(mm);
                        }
                    }
                    for (String u : String.valueOf(r.get("urlPath")).split(",")) {
                        nav.put(u.strip(), list);
                    }
                }
            } catch (RuntimeException e) {
                nav.clear(); // no navigation: the first screen evidence stays the trigger
            }
        }
        return screenEvidence(fe, (String) link.get("trigger"), (String) link.get("screenFile"), ev,
                urlMenu == null ? null : urlMenu.menuId(), urlMenu == null ? null : urlMenu.path(),
                file -> feRun == null || file == null ? null : facts.findScreenByFile(feRun, file),
                code -> labels == null ? null : labels.text(roots, code), file -> navDepth(file, nav));
    }

    /**
     * How many screens a person passes from the menu to a screen file: 0 for a screen a menu opens, 1 for one a button
     * or grid row of that screen opens, ... A screen is the one a URL of its folder renders when the file name ends with
     * the URL's last segment ({@code CpclSatAplcntView.jsp} ← {@code view.do}); its openers are the screen evidence of
     * that URL. {@link Integer#MAX_VALUE} when unknown.
     */
    public static int navDepth(String file, Map<String, List<Map<String, Object>>> nav) {
        if (file == null || nav.isEmpty()) {
            return Integer.MAX_VALUE;
        }
        Map<String, Integer> depth = new LinkedHashMap<>();
        return navDepth(file, nav, depth, 0);
    }

    private static int navDepth(String file, Map<String, List<Map<String, Object>>> nav, Map<String, Integer> seen, int level) {
        if (seen.containsKey(file)) {
            return seen.get(file);
        }
        seen.put(file, Integer.MAX_VALUE);
        if (level > 5) {
            return Integer.MAX_VALUE;
        }
        String name = file.substring(file.lastIndexOf('/') + 1).replaceAll("\\.[A-Za-z]+$", "").toLowerCase(Locale.ROOT);
        int bestLen = 0;
        List<List<Map<String, Object>>> openers = new ArrayList<>();
        for (Map.Entry<String, List<Map<String, Object>>> e : nav.entrySet()) {
            String u = e.getKey();
            String seg = u.substring(u.lastIndexOf('/') + 1).replaceAll("\\.[A-Za-z]+$", "").toLowerCase(Locale.ROOT);
            if (seg.length() < 3 || !name.endsWith(seg)) {
                continue;
            }
            if (seg.length() > bestLen) {
                bestLen = seg.length();
                openers.clear();
            }
            if (seg.length() == bestLen) {
                openers.add(e.getValue());
            }
        }
        int best = Integer.MAX_VALUE;
        for (List<Map<String, Object>> list : openers) {
            for (Map<String, Object> o : list) {
                Object f = o.get("file");
                String t = o.get("trigger") == null ? "" : String.valueOf(o.get("trigger"));
                if (f == null && t.startsWith("메뉴:")) {
                    best = 0;
                } else if (f != null && !file.equals(f)) {
                    int d = navDepth(String.valueOf(f), nav, seen, level + 1);
                    if (d != Integer.MAX_VALUE) {
                        best = Math.min(best, d + 1);
                    }
                }
            }
        }
        seen.put(file, best);
        return best;
    }

    private static final java.util.regex.Pattern LABEL = java.util.regex.Pattern.compile("\\[([^\\]]+)]");
    private static final java.util.regex.Pattern TAG = java.util.regex.Pattern.compile("<([A-Za-z][\\w:-]*)>");
    private static final java.util.regex.Pattern MSG_CODE = java.util.regex.Pattern.compile("[A-Za-z][\\w-]*(\\.[\\w-]+)+");

    /**
     * Builds the evidence from the stored judgment. The trigger evidence is the first one in a screen file (a button
     * of a screen), else the menu one; a "메뉴: a > b" evidence marks that opening the menu calls the entry.
     */
    public static TestGenFacts.ScreenEvidence screenEvidence(Long feRunId, String trigger, String screenFile, List<Map<String, Object>> evidence,
                                                            String urlMenuId, String urlMenu, java.util.function.Function<String, Map<String, Object>> screenOf,
                                                            java.util.function.Function<String, String> message) {
        return screenEvidence(feRunId, trigger, screenFile, evidence, urlMenuId, urlMenu, screenOf, message, file -> Integer.MAX_VALUE);
    }

    /**
     * @param depthOf screens a person passes from the menu to a screen file ({@link #navDepth}): of the screens whose button
     *                calls the entry, the one nearest to the menu is the trigger (a list → its view's [삭제], not the
     *                modify screen only that view opens)
     */
    public static TestGenFacts.ScreenEvidence screenEvidence(Long feRunId, String trigger, String screenFile, List<Map<String, Object>> evidence,
                                                            String urlMenuId, String urlMenu, java.util.function.Function<String, Map<String, Object>> screenOf,
                                                            java.util.function.Function<String, String> message,
                                                            java.util.function.ToIntFunction<String> depthOf) {
        String menuPath = null;
        int pickDepth = Integer.MAX_VALUE;
        Map<String, Object> pick = null;
        for (Map<String, Object> e : evidence) {
            if (!"LINKED".equals(e.get("status"))) {
                continue;
            }
            String t = e.get("trigger") == null ? null : String.valueOf(e.get("trigger"));
            if (e.get("file") == null && t != null && t.startsWith("메뉴:")) {
                if (menuPath == null) {
                    menuPath = t.substring(3).strip();
                }
            } else if (e.get("file") != null) {
                int d = depthOf.applyAsInt(String.valueOf(e.get("file")));
                if (pick == null || d < pickDepth) {
                    pick = e;
                    pickDepth = d;
                }
            }
        }
        boolean menuTrigger = menuPath != null;
        String file = pick != null ? String.valueOf(pick.get("file")) : menuTrigger ? null : screenFile;
        String trig = pick != null ? (pick.get("chain") != null ? String.valueOf(pick.get("chain"))
                : pick.get("trigger") == null ? null : String.valueOf(pick.get("trigger"))) : trigger;
        Integer line = pick != null && pick.get("line") instanceof Number n && n.intValue() > 0 ? n.intValue() : null;
        String chain = pick != null && pick.get("chain") != null ? String.valueOf(pick.get("chain"))
                : pick == null && trigger != null && trigger.contains(" → ") ? trigger : null;

        String code = null;
        String label = null;
        String element = null;
        String head = trig == null ? null : trig.split(" → ")[0];
        if (head != null && !head.startsWith("메뉴:")) {
            java.util.regex.Matcher lm = LABEL.matcher(head);
            if (lm.find()) {
                String raw = lm.group(1).strip();
                if (MSG_CODE.matcher(raw).matches()) {
                    code = raw;
                    String text = message.apply(raw);
                    label = text != null ? text : raw;
                } else {
                    label = raw;
                }
            } else {
                java.util.regex.Matcher tm = TAG.matcher(head);
                element = tm.find() ? tm.group(1).toLowerCase(Locale.ROOT) : null;
            }
        }
        if (chain != null && code != null && label != null && !label.equals(code)) {
            chain = chain.replace("[" + code + "]", "[" + label + "]");
        }
        String screenKey = null;
        String screenName = null;
        if (file != null) {
            Map<String, Object> s = screenOf.apply(file);
            if (s != null) {
                screenKey = (String) s.get("screenKey");
                screenName = (String) s.get("screenName");
            }
        }
        return new TestGenFacts.ScreenEvidence(feRunId, trig, file, line, screenKey, screenName, label, code, element, chain,
                urlMenuId, menuPath != null ? menuPath : urlMenu, menuTrigger);
    }

    static String menuPath(Map<String, Object> p) {
        List<String> parts = new ArrayList<>();
        for (String k : new String[] {"menuGroupName", "midMenuName", "menuName"}) {
            Object v = p.get(k);
            if (v != null && !String.valueOf(v).isBlank() && (parts.isEmpty() || !parts.get(parts.size() - 1).equals(v))) {
                parts.add(String.valueOf(v).strip());
            }
        }
        return parts.isEmpty() ? (String) p.get("menuId") : String.join(" > ", parts);
    }

    @SuppressWarnings("unchecked")
    static List<Map<String, Object>> annotations(String json) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object o : JsonUtil.toList(json)) {
            if (o instanceof Map<?, ?> m) {
                out.add((Map<String, Object>) m);
            }
        }
        return out;
    }

    static List<String> strings(String json) {
        List<String> out = new ArrayList<>();
        Object v = JsonUtil.parse(json);
        if (v instanceof Collection<?> c) {
            for (Object o : c) {
                if (o instanceof Map<?, ?> m && m.get("locator") != null) {
                    out.add(String.valueOf(m.get("locator")));
                } else if (o != null && !(o instanceof Map)) {
                    out.add(String.valueOf(o));
                }
            }
        }
        return out;
    }

    static int i(Object o) {
        return ((Number) o).intValue();
    }

    static long l(Object o) {
        return ((Number) o).longValue();
    }
}
