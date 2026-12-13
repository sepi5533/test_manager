package com.testmanager.analyzer.system.runset;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Analysis profile of a system type (system_info_manager 6.2): which source roles it needs, which function unit
 * kinds it gets and how an analysis set orders the RUNs of its source units.
 */
public record AnalysisProfile(String systemType, String needs, Set<String> unitKinds, String testDefault) {

    private static final Map<String, AnalysisProfile> PROFILES = new LinkedHashMap<>();

    static {
        add("WEB_SSR", "FULL 1개, 또는 BACKEND + FRONTEND", Set.of("MENU", "COMMON", "JOB"), "화면 자동 조작 + API 대체");
        add("WEB_SPA", "BACKEND + FRONTEND(별도 저장소)", Set.of("MENU", "COMMON", "JOB"), "화면 자동 조작 + API");
        add("API", "BACKEND", Set.of("API", "JOB"), "API 직접 호출");
        add("BATCH", "BACKEND", Set.of("JOB", "API"), "사람 보조 (배치 실행)");
        add("MIXED", "유형별 조합", Set.of("MENU", "COMMON", "API", "JOB"), "단위별");
        add("EAI", "BACKEND", Set.of("API", "JOB"), "연계 인터페이스 직접 호출");
        add("FEP", "BACKEND", Set.of("API", "JOB"), "대외 전문 송수신 직접 호출");
        add("INTERFACE", "BACKEND", Set.of("API", "JOB"), "인터페이스 직접 호출");
    }

    /** System types that have screens. */
    private static final Set<String> SCREEN_TYPES = Set.of("WEB_SSR", "WEB_SPA", "MIXED");

    /**
     * Whether the system type has screens: its process flows split into screen flows (an endpoint a screen calls) and
     * backend-only flows. API, batch and interface systems (EAI, FEP) only have backend-only flows. An unknown type
     * (system not registered) is treated as having screens.
     */
    public static boolean hasScreens(String systemType) {
        return systemType == null || !PROFILES.containsKey(systemType) || SCREEN_TYPES.contains(systemType);
    }

    private static void add(String type, String needs, Set<String> kinds, String test) {
        PROFILES.put(type, new AnalysisProfile(type, needs, new LinkedHashSet<>(kinds), test));
    }

    /** Profile of a type; an unknown or missing type (system not registered) gets every unit kind. */
    public static AnalysisProfile of(String systemType) {
        AnalysisProfile p = systemType == null ? null : PROFILES.get(systemType);
        return p != null ? p : new AnalysisProfile(systemType, "-", new LinkedHashSet<>(List.of("MENU", "COMMON", "API", "JOB")), "-");
    }

    public static List<AnalysisProfile> all() {
        return List.copyOf(PROFILES.values());
    }

    /** Source unit as the planner needs it. role: BACKEND / COMMON / FRONTEND / FULL / SQL / DOC. */
    public record Unit(long sourceId, String name, String role, Long linkSourceId) {

        String runKind() {
            return switch (role) {
                case "BACKEND", "COMMON" -> "BACKEND";
                case "FRONTEND" -> "FRONTEND";
                case "FULL" -> "FULL";
                default -> null;
            };
        }
    }

    /**
     * One step of a set. linkTo: index of the backend step a FRONTEND RUN links to. baseBe / baseFe: the step whose
     * RUN becomes the baseline when the set completes with "promote".
     */
    public record Step(int index, long sourceId, String sourceName, String kind, Integer linkTo, boolean baseBe, boolean baseFe) {
    }

    /**
     * Steps for the given source units (in their order, already filtered to the ones chosen). Screen units come with
     * the backend they link to (their LINK_SOURCE_ID, else the first backend unit); FULL runs alone; a type without
     * screens runs its backend units.
     */
    public List<Step> plan(List<Unit> units) {
        List<Unit> runnable = units.stream().filter(u -> u.runKind() != null).toList();
        List<Unit> backends = runnable.stream().filter(u -> "BACKEND".equals(u.runKind())).toList();
        List<Unit> screens = runnable.stream().filter(u -> "FRONTEND".equals(u.runKind())).toList();
        List<Unit> fulls = runnable.stream().filter(u -> "FULL".equals(u.runKind())).toList();
        boolean web = unitKinds.contains("MENU");
        List<Step> out = new ArrayList<>();
        Map<Long, Integer> backendStep = new LinkedHashMap<>();
        if (web && !screens.isEmpty()) {
            for (Unit s : screens) {
                Unit be = s.linkSourceId() == null ? null
                        : backends.stream().filter(b -> b.sourceId() == s.linkSourceId()).findFirst().orElse(null);
                if (be == null && !backends.isEmpty()) {
                    be = backends.get(0);
                }
                Integer link = null;
                if (be != null) {
                    final Unit b = be;
                    link = backendStep.computeIfAbsent(b.sourceId(), id -> {
                        out.add(new Step(out.size(), b.sourceId(), b.name(), "BACKEND", null, false, false));
                        return out.size() - 1;
                    });
                }
                out.add(new Step(out.size(), s.sourceId(), s.name(), "FRONTEND", link, false, false));
            }
        } else if (web && !fulls.isEmpty()) {
            Unit f = fulls.get(0);
            out.add(new Step(0, f.sourceId(), f.name(), "FULL", null, false, false));
        } else {
            for (Unit b : backends) {
                out.add(new Step(out.size(), b.sourceId(), b.name(), "BACKEND", null, false, false));
            }
            for (Unit f : fulls) {
                out.add(new Step(out.size(), f.sourceId(), f.name(), "FULL", null, false, false));
            }
        }
        return markBaseline(out);
    }

    /** Baseline steps: the first screen step (or FULL) and the backend it links to; without screens the first backend. */
    static List<Step> markBaseline(List<Step> steps) {
        Step fe = steps.stream().filter(s -> !"BACKEND".equals(s.kind())).findFirst().orElse(null);
        Integer be = fe == null ? (steps.isEmpty() ? null : 0) : "FULL".equals(fe.kind()) ? fe.index() : fe.linkTo();
        List<Step> out = new ArrayList<>();
        for (Step s : steps) {
            boolean isBe = be != null && s.index() == be;
            boolean isFe = fe != null && s.index() == fe.index();
            out.add(new Step(s.index(), s.sourceId(), s.sourceName(), s.kind(), s.linkTo(), isBe, isFe));
        }
        return out;
    }
}
