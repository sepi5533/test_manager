package com.testmanager.analyzer.impact;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.testmanager.analyzer.impact.ImpactPropagator.Change;
import com.testmanager.analyzer.impact.ImpactPropagator.Item;

/**
 * Screen impact (impact analysis phase 3, design 5장): which screens, buttons and menus have to be checked again, and where
 * a screen's API call may break. Pure: the caller loads the screen graph of a screen RUN and the changes.
 *
 * <p>Rules: CHG a changed screen, route, element, screen call or menu (A); R10 screens using a changed file (screen file
 * A, rendered component B, imported module B one step away, C further, C/LOW for a file most screens share); R11 the API
 * of an added / removed / re-linked screen call (B); R9 the screen calls, their buttons and screens reaching an API the
 * backend impact found (A/B → B, C → C); MNU the menus of every screen found (same level).
 */
public final class ScreenImpactPropagator {

    public record Screen(long id, String key, String name, String file, String route) {
    }

    public record MenuLink(long screenId, String menuId, String menuName, String conf) {
    }

    /** A screen call. element*: the button (or other element) whose event makes the call, when known. */
    public record FeCall(long id, long screenId, String httpMethod, String url, String targetKey, String targetName,
                         String matchStatus, String file, Integer line, Long elementId, String elementKey, String elementName) {
    }

    /** An API (entry point) the backend impact found: its method key, level and how it was reached. */
    public record ApiImpact(String key, String name, String level, String conf, String path, long causeChgId, String causeName, Set<Long> causes) {
    }

    /** A screen call change of TB_CHG_ITEM (any origin), for the link risks. */
    public record CallChange(long chgId, String changeType, String name, String file, Map<String, Object> detail) {
    }

    /**
     * Screen graph of a screen RUN. baseScreensOfFile: file → screen keys of the base RUN (for removed files).
     */
    public record Graph(long feRunId, Map<Long, Screen> screens, List<ScreenImpactService.ScreenFile> files,
                        Map<String, List<String>> baseScreensOfFile, List<MenuLink> menus, List<FeCall> calls) {
    }

    public record Risk(String type, String severity, Long screenId, String screenName, String menuName, String httpMethod, String url,
                       String apiName, String file, Integer line, String message, Long causeChgId) {
    }

    /** causes: every change that reaches an item, by {@link ImpactPropagator#ref}. */
    public record Result(List<Item> items, List<Risk> risks, List<String> notes, Map<String, Set<Long>> causes) {
    }

    private static final String LEVELS = "ABCD";
    private static final String CONFS = "HIGH MEDIUM LOW";
    private static final String FE = "FRONTEND";

    private final Graph g;
    private final int sharedScreens;
    private final Map<String, Screen> byKey = new HashMap<>();
    private final Map<String, List<ScreenImpactService.ScreenFile>> usersOf = new HashMap<>();
    private final Map<Long, List<MenuLink>> menusOf = new HashMap<>();
    private final Map<String, Item> items = new LinkedHashMap<>();
    private final Map<String, Set<Long>> causes = new HashMap<>();
    private final List<Risk> risks = new ArrayList<>();
    private final List<String> notes = new ArrayList<>();

    private ScreenImpactPropagator(Graph g, int sharedScreens) {
        this.g = g;
        this.sharedScreens = sharedScreens;
        g.screens().values().forEach(s -> byKey.put(s.key(), s));
        for (ScreenImpactService.ScreenFile f : g.files()) {
            usersOf.computeIfAbsent(f.file(), k -> new ArrayList<>()).add(f);
        }
        for (MenuLink m : g.menus()) {
            menusOf.computeIfAbsent(m.screenId(), k -> new ArrayList<>()).add(m);
        }
    }

    /**
     * changes: SOURCE changes of the RUN (screen ones and files); callChanges: screen call changes of any origin (link
     * risks); backendChanges: entry changes of the backend (removed / changed API → screens calling it); apis: entry points
     * the backend impact reached.
     */
    public static Result propagate(Graph g, List<Change> changes, List<CallChange> callChanges, List<Change> backendChanges,
                                   List<ApiImpact> apis, int sharedScreens) {
        ScreenImpactPropagator p = new ScreenImpactPropagator(g, sharedScreens);
        for (Change c : changes) {
            p.change(c);
        }
        p.apis(apis);
        p.menus();
        p.linkRisks(callChanges);
        p.endpointRisks(backendChanges);
        List<Item> out = new ArrayList<>(p.items.values());
        out.replaceAll(p::withCauses);
        out.sort(Comparator.comparing(Item::level).thenComparing(i -> CONFS.indexOf(i.conf())).thenComparing(Item::distance)
                .thenComparing(Item::objType).thenComparing(Item::key));
        p.risks.sort(Comparator.comparing((Risk r) -> CONFS.indexOf(r.severity())).thenComparing(r -> nz(r.screenName())));
        return new Result(out, p.risks, p.notes, p.causes);
    }

    // ------------------------------------------------------------------ changes

    private void change(Change c) {
        if (!FE.equals(c.domain()) && !"FILE".equals(c.objType())) {
            return;
        }
        switch (c.objType()) {
            case "FILE" -> file(c);
            case "SCREEN" -> {
                Screen s = c.objId() == null ? null : g.screens().get(c.objId());
                String why = switch (c.changeType()) {
                    case "ADDED" -> "추가된 화면: 화면 전체 확인";
                    case "REMOVED" -> "삭제된 화면: 이 화면으로 가던 메뉴·링크 확인";
                    default -> "화면 파일이 바뀜: 화면 동작 확인";
                };
                if (s != null) {
                    put(screenItem(s, "A", "HIGH", 0, "CHG", why, s.name(), c));
                } else {
                    put(new Item(FE, "SCREEN", "A", "HIGH", c.objName(), c.objKey(), null, 0, "CHG", why, c.objName(), c.chgId(),
                            c.objName(), 1, c.file(), null, null));
                }
            }
            case "ROUTE" -> screenOf(c).ifPresent(s -> put(screenItem(s, "A", "HIGH", 0, "CHG",
                    "화면 주소가 바뀜 (" + c.detail() + "): 메뉴·링크·즐겨찾기 확인", s.name(), c)));
            case "ELEMENT" -> {
                put(new Item(FE, "ELEMENT", "A", "HIGH", c.objName(), c.objKey(), c.objId(), 0, "CHG",
                        c.detail() + ": 요소 동작·입력 검증 확인", c.objName(), c.chgId(), c.objName(), 1, c.file(), null, null));
                screenOf(c).ifPresent(s -> put(screenItem(s, "A", "HIGH", 0, "CHG", "화면 요소가 바뀜: 화면 동작 확인", c.objName(), c)));
            }
            case "FE_CALL" -> {
                put(new Item(FE, "FE_CALL", "A", "HIGH", c.objName(), c.objKey(), c.objId(), 0, "CHG",
                        c.detail() + ": 호출 결과·화면 반영 확인", c.objName(), c.chgId(), c.objName(), 1, c.file(), null, null));
                screenOf(c).ifPresent(s -> put(screenItem(s, "A", "HIGH", 0, "CHG", "화면의 API 호출이 바뀜: 화면 동작 확인", c.objName(), c)));
                callApi(c);
            }
            case "MENU" -> put(new Item(FE, "MENU", "A", "HIGH", c.objName(), c.objKey(), null, 0, "CHG",
                    c.detail() + ": 메뉴 표시·이동 확인", c.objName(), c.chgId(), c.objName(), 1, null, null, null));
            default -> {
                // CONFIG of the screens (package.json ...): not traced to screens
            }
        }
    }

    /** R10: the screens using a changed file. */
    private void file(Change c) {
        String f = c.objKey();
        List<ScreenImpactService.ScreenFile> users = usersOf.getOrDefault(f, List.of());
        if ("REMOVED".equals(c.changeType()) && users.isEmpty()) {
            for (String key : g.baseScreensOfFile().getOrDefault(f, List.of())) {
                Screen s = byKey.get(key);
                if (s != null) {
                    put(screenItem(s, "B", "MEDIUM", 1, "R10", "삭제된 파일 " + name(f) + "를 기준 회차에서 쓰던 화면: 화면 동작 확인",
                            name(f) + " ⋯ " + s.name(), c));
                }
            }
            return;
        }
        boolean shared = users.size() > sharedScreens;
        if (shared) {
            notes.add("공통 파일 " + name(f) + "가 바뀜 (화면 " + users.size() + "개가 사용): 화면 전체 점검 권고");
        }
        for (ScreenImpactService.ScreenFile u : users) {
            Screen s = g.screens().get(u.screenId());
            if (s == null) {
                continue;
            }
            String level;
            String conf;
            String why;
            switch (u.role()) {
                case "ENTRY" -> {
                    level = "A";
                    conf = "HIGH";
                    why = "화면 파일이 바뀜";
                }
                case "COMPONENT", "INCLUDE" -> {
                    level = "B";
                    conf = "HIGH";
                    why = ("INCLUDE".equals(u.role()) ? "포함하는 파일 " : "화면이 그리는 컴포넌트 ") + name(f) + "가 바뀜";
                }
                default -> {
                    level = u.depth() <= 1 ? "B" : "C";
                    conf = "MEDIUM";
                    why = "화면이 가져다 쓰는 " + name(f) + "가 바뀜" + (u.depth() <= 1 ? "" : " (" + u.depth() + "단계 import)");
                }
            }
            if (shared && !"ENTRY".equals(u.role())) {
                level = LEVELS.indexOf(level) < LEVELS.indexOf("C") ? "C" : level;
                conf = "LOW";
                why += " · 화면 " + users.size() + "개가 함께 쓰는 공통 파일";
            }
            put(screenItem(s, level, conf, "ENTRY".equals(u.role()) ? 0 : Math.max(1, u.depth()), "R10", why + ": 화면 동작 확인",
                    "ENTRY".equals(u.role()) ? s.name() : name(f) + " ⋯ " + s.name(), c));
        }
    }

    /** R11: the API an added / removed / re-linked screen call reaches. */
    private void callApi(Change c) {
        Map<String, Object> d = c.objId() == null ? null : callDetail(c);
        for (FeCall call : g.calls()) {
            if (c.objId() != null && call.id() == c.objId() && call.targetKey() != null) {
                put(new Item(FE, "ENTRY", "B", "MEDIUM", call.targetName(), call.targetKey(), null, 1, "R11",
                        "화면 호출이 " + verb(c.changeType()) + ": 이 API가 화면 요청을 받는지 확인", c.objName() + " ⋯ " + call.targetName(),
                        c.chgId(), c.objName(), 1, null, null, d));
                return;
            }
        }
    }

    // ------------------------------------------------------------------ backend → screens

    /** R9: the screen calls of the APIs the backend impact reached, their buttons and screens. */
    private void apis(List<ApiImpact> apis) {
        if (apis.isEmpty()) {
            return;
        }
        Map<String, List<FeCall>> callsOf = new HashMap<>();
        for (FeCall c : g.calls()) {
            if (c.targetKey() != null) {
                callsOf.computeIfAbsent(c.targetKey(), k -> new ArrayList<>()).add(c);
            }
        }
        for (ApiImpact a : apis) {
            String level = "C".equals(a.level()) || "D".equals(a.level()) ? a.level() : "B";
            for (FeCall c : callsOf.getOrDefault(a.key(), List.of())) {
                Screen s = g.screens().get(c.screenId());
                if (s == null) {
                    continue;
                }
                String call = ScreenChangeDetector.callText(c.httpMethod(), c.url());
                String path = nz(a.path()) + " ⋯ " + s.name();
                Map<String, Object> d = new LinkedHashMap<>();
                d.put("feRunId", g.feRunId());
                d.put("api", a.name());
                Change cause = new Change(a.causeChgId(), "BACKEND", "ENTRY", "", a.causeName(), a.key(), null, null, null, null);
                put(new Item(FE, "FE_CALL", level, a.conf(), s.name() + " › " + call, s.key() + "|" + c.id(), c.id(), 1, "R9",
                        "영향 받는 API " + a.name() + "를 부르는 화면 호출: 요청·응답 처리 확인", path, a.causeChgId(), a.causeName(), 1,
                        c.file(), c.line(), d), a.causes());
                if (c.elementId() != null) {
                    put(new Item(FE, "ELEMENT", level, a.conf(), s.name() + " › " + nz(c.elementName()), s.key() + "|" + c.elementKey(),
                            c.elementId(), 1, "R9", "누르면 영향 받는 API " + a.name() + "를 부름: 버튼 동작 확인", path, a.causeChgId(),
                            a.causeName(), 1, c.file(), c.line(), d), a.causes());
                }
                put(screenItem(s, level, a.conf(), 1, "R9", "영향 받는 API " + a.name() + "를 부름 (" + call + "): 화면 동작 확인", path, cause), a.causes());
            }
        }
    }

    /** MNU: the menus of every screen found, at the screen's level. */
    private void menus() {
        for (Item i : new ArrayList<>(items.values())) {
            if (!"SCREEN".equals(i.objType()) || i.objId() == null) {
                continue;
            }
            for (MenuLink m : menusOf.getOrDefault(i.objId(), List.of())) {
                String conf = CONFS.indexOf(nz(m.conf())) > CONFS.indexOf(i.conf()) && m.conf() != null && CONFS.contains(m.conf())
                        ? m.conf() : i.conf();
                put(new Item(FE, "MENU", i.level(), conf, m.menuName(), m.menuId(), null, i.distance() + 1, "MNU",
                        "메뉴 화면 " + i.name() + "에 영향: 메뉴에서 들어가 확인", i.path() + " ⋯ " + m.menuName(), i.causeChgId(),
                        i.causeName(), 1, null, null, null), Set.copyOf(causes.get(ImpactPropagator.ref(i))));
            }
        }
    }

    // ------------------------------------------------------------------ risks

    /** Screen calls added without an API, or no longer linked to the API they reached in the base RUN. */
    private void linkRisks(List<CallChange> changes) {
        for (CallChange c : changes) {
            Map<String, Object> d = c.detail() == null ? Map.of() : c.detail();
            String before = str(d.get("matchBefore"));
            String after = str(d.get("matchAfter"));
            Long sid = d.get("screenId") instanceof Number n ? n.longValue() : null;
            Screen s = sid == null ? null : g.screens().get(sid);
            Integer line = d.get("line") instanceof Number n ? n.intValue() : null;
            if ("ADDED".equals(c.changeType()) && !"MATCHED".equals(after)) {
                risks.add(new Risk("CALL_UNMATCHED", "MEDIUM", sid, s == null ? null : s.name(), menuNames(sid), str(d.get("httpMethod")),
                        str(d.get("url")), null, c.file(), line, "새 화면 호출에 맞는 API가 없음 (" + after + "): 주소·HTTP 메서드 또는 백엔드 확인",
                        c.chgId()));
            } else if ("MODIFIED".equals(c.changeType()) && "MATCHED".equals(before) && !"MATCHED".equals(after)) {
                risks.add(new Risk("LINK_LOST", "HIGH", sid, s == null ? null : s.name(), menuNames(sid), str(d.get("httpMethod")),
                        str(d.get("url")), str(d.get("targetName")), c.file(), line,
                        "기준 회차에서는 연결되던 화면 호출이 이제 API를 못 찾음 (" + after + "): 백엔드 주소 변경·삭제 확인", c.chgId()));
            }
        }
    }

    /** Removed or re-addressed APIs that screens still call. */
    private void endpointRisks(List<Change> backend) {
        Map<String, List<FeCall>> callsOf = new HashMap<>();
        for (FeCall c : g.calls()) {
            if (c.targetKey() != null) {
                callsOf.computeIfAbsent(c.targetKey(), k -> new ArrayList<>()).add(c);
            }
        }
        for (Change b : backend) {
            if (!"ENTRY".equals(b.objType()) || !("REMOVED".equals(b.changeType()) || "ENTRY_CHANGED".equals(b.changeType()))) {
                continue;
            }
            Set<FeCall> hit = new HashSet<>(callsOf.getOrDefault(b.objKey(), List.of()));
            if (b.baseKey() != null) {
                hit.addAll(callsOf.getOrDefault(b.baseKey(), List.of()));
            }
            boolean removed = "REMOVED".equals(b.changeType());
            for (FeCall c : hit) {
                Screen s = g.screens().get(c.screenId());
                risks.add(new Risk(removed ? "ENDPOINT_REMOVED" : "URL_CHANGED", "HIGH", c.screenId(), s == null ? null : s.name(),
                        menuNames(c.screenId()), c.httpMethod(), c.url(), b.objName(), c.file(), c.line(),
                        removed ? "화면이 부르는 API가 삭제됨: 화면 호출 수정 또는 API 복구 필요"
                                : "화면이 부르는 API의 주소·HTTP 메서드가 바뀜 (" + b.detail() + "): 화면 호출 주소 확인",
                        b.chgId()));
            }
        }
    }

    // ------------------------------------------------------------------ helpers

    private java.util.Optional<Screen> screenOf(Change c) {
        if ("SCREEN".equals(c.objType()) || "ROUTE".equals(c.objType())) {
            return java.util.Optional.ofNullable(c.objId() == null ? null : g.screens().get(c.objId()));
        }
        String key = c.objKey() == null ? null : c.objKey().substring(0, Math.max(0, c.objKey().indexOf('|')));
        return java.util.Optional.ofNullable(key == null ? null : byKey.get(key));
    }

    private Map<String, Object> callDetail(Change c) {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("feRunId", g.feRunId());
        d.put("callId", c.objId());
        return d;
    }

    private String menuNames(Long screenId) {
        if (screenId == null) {
            return null;
        }
        List<String> names = new ArrayList<>();
        for (MenuLink m : menusOf.getOrDefault(screenId, List.of())) {
            if (!names.contains(m.menuName())) {
                names.add(m.menuName());
            }
        }
        return names.isEmpty() ? null : String.join(", ", names);
    }

    private Item screenItem(Screen s, String level, String conf, int distance, String rule, String reason, String path, Change c) {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("feRunId", g.feRunId());
        if (s.route() != null) {
            d.put("route", s.route());
        }
        return new Item(FE, "SCREEN", level, conf, s.name(), s.key(), s.id(), distance, rule, reason, path, c.chgId(), c.objName(), 1,
                s.file(), null, d);
    }

    private Item withCauses(Item i) {
        int n = causes.getOrDefault(ImpactPropagator.ref(i), Set.of()).size();
        return new Item(i.domain(), i.objType(), i.level(), i.conf(), i.name(), i.key(), i.objId(), i.distance(), i.rule(), i.reason(),
                i.path(), i.causeChgId(), i.causeName(), Math.max(1, n), i.file(), i.line(), i.detail());
    }

    private void put(Item i, Set<Long> all) {
        put(i);
        causes.get(ImpactPropagator.ref(i)).addAll(all);
    }

    /** Keeps the strongest item per object: higher level, then higher confidence, then shorter path. */
    private void put(Item i) {
        String k = ImpactPropagator.ref(i);
        causes.computeIfAbsent(k, x -> new HashSet<>()).add(i.causeChgId());
        Item cur = items.get(k);
        if (cur == null || better(i, cur)) {
            items.put(k, i);
        }
    }

    private static boolean better(Item a, Item b) {
        int l = LEVELS.indexOf(a.level()) - LEVELS.indexOf(b.level());
        if (l != 0) {
            return l < 0;
        }
        int c = CONFS.indexOf(a.conf()) - CONFS.indexOf(b.conf());
        if (c != 0) {
            return c < 0;
        }
        return a.distance() < b.distance();
    }

    private static String verb(String changeType) {
        return switch (changeType) {
            case "ADDED" -> "추가됨";
            case "REMOVED" -> "삭제됨";
            default -> "다른 API로 연결됨";
        };
    }

    private static String name(String path) {
        if (path == null) {
            return "";
        }
        int s = path.lastIndexOf('/');
        return s < 0 ? path : path.substring(s + 1);
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
