package com.testmanager.analyzer.frontend.link;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.frontend.model.ApiCallFact;
import com.testmanager.analyzer.frontend.model.ElementFact;
import com.testmanager.analyzer.frontend.model.MenuFact;
import com.testmanager.analyzer.frontend.model.MenuProgramFact;
import com.testmanager.analyzer.frontend.model.MenuScreenFact;
import com.testmanager.analyzer.frontend.model.ScreenFact;
import com.testmanager.analyzer.frontend.model.UserDecision;
import com.testmanager.analyzer.model.IssueCollector;
import com.testmanager.analyzer.model.MethodFact;

/**
 * Applies USER_FE_MAPPING decisions (design 9.5). Analysis facts are never edited by people;
 * decisions are keyed by stable keys and re-applied on every RUN. Target keys:
 * <ul>
 * <li>MENU: MENU_ID</li>
 * <li>SCREEN_TYPE: SCREEN_KEY — {"screenType": "P"}</li>
 * <li>API_CALL: SCREEN_KEY|URL_NORM — {"methodKey": "..."} (OVERRIDE) or EXCLUDE</li>
 * <li>MENU_SCREEN: MENU_ID|SCREEN_KEY — ADD / EXCLUDE / OVERRIDE {"reachType": ...}</li>
 * <li>MENU_PROGRAM: MENU_ID|CONTROLLER (simple name or FQN) — EXCLUDE / OVERRIDE / ADD</li>
 * <li>ELEMENT_LOCATOR: SCREEN_KEY|ELEMENT_KEY — {"locator": "..."}</li>
 * </ul>
 * Decisions whose target is not in the RUN are reported (FE-060).
 */
public class DecisionApplier {

    private final List<UserDecision> decisions;
    private final Set<UserDecision> applied = new HashSet<>();

    public DecisionApplier(List<UserDecision> decisions) {
        this.decisions = decisions == null ? List.of() : decisions.stream().filter(UserDecision::isActive).toList();
    }

    private List<UserDecision> of(String kind) {
        return decisions.stream().filter(d -> kind.equals(d.getTargetKind())).toList();
    }

    private static Map<String, Object> value(UserDecision d) {
        return JsonUtil.toMap(d.getValueJson());
    }

    private static String str(Map<String, Object> v, String k) {
        Object o = v.get(k);
        return o == null ? null : String.valueOf(o);
    }

    public void applyMenus(List<MenuFact> menus) {
        for (UserDecision d : of("MENU")) {
            MenuFact m = menus.stream().filter(x -> x.getMenuId().equals(d.getTargetKey())).findFirst().orElse(null);
            Map<String, Object> v = value(d);
            switch (d.getAction()) {
                case "EXCLUDE" -> {
                    if (m != null) {
                        menus.remove(m);
                        applied.add(d);
                    }
                }
                case "ADD", "OVERRIDE" -> {
                    if (m == null && "OVERRIDE".equals(d.getAction())) {
                        continue;
                    }
                    if (m == null) {
                        m = new MenuFact();
                        m.setMenuId(d.getTargetKey());
                        m.setMenuSource("MANUAL");
                        m.setMenuLevel(3);
                        menus.add(m);
                    }
                    if (str(v, "menuName") != null) {
                        m.setMenuName(str(v, "menuName"));
                    }
                    if (str(v, "midMenuName") != null) {
                        m.setMidMenuName(str(v, "midMenuName"));
                    }
                    if (str(v, "menuGroupName") != null) {
                        m.setMenuGroupName(str(v, "menuGroupName"));
                    }
                    if (str(v, "systemName") != null) {
                        m.setSystemName(str(v, "systemName"));
                    }
                    if (str(v, "entryUrl") != null) {
                        m.setEntryUrl(str(v, "entryUrl"));
                        m.setEntryUrlNorm(null);
                    }
                    if (str(v, "sortOrder") != null) {
                        m.setSortOrder(Integer.valueOf(str(v, "sortOrder").replaceAll("\\.0$", "")));
                    }
                    if (str(v, "commonFeatures") != null) {
                        m.setCommonFeatures(str(v, "commonFeatures"));
                    }
                    if (m.getMenuName() == null) {
                        m.setMenuName(m.getMenuId());
                    }
                    applied.add(d);
                }
                default -> applied.add(d);
            }
        }
    }

    public void applyScreenTypes(List<ScreenFact> screens) {
        for (UserDecision d : of("SCREEN_TYPE")) {
            ScreenFact s = screens.stream().filter(x -> x.getScreenKey().equals(d.getTargetKey())).findFirst().orElse(null);
            if (s == null) {
                continue;
            }
            String t = str(value(d), "screenType");
            if ("OVERRIDE".equals(d.getAction()) && t != null && t.matches("[LRVPIX]")) {
                s.setScreenType(t);
                s.setTypeRule("MANUAL");
            }
            applied.add(d);
        }
    }

    /** Before closure: target overrides and exclusions of calls. */
    public void applyCalls(List<ApiCallFact> calls, Map<Long, ScreenFact> screens, BackendModel be) {
        for (UserDecision d : of("API_CALL")) {
            for (Iterator<ApiCallFact> it = calls.iterator(); it.hasNext(); ) {
                ApiCallFact c = it.next();
                ScreenFact s = screens.get(c.getScreenId());
                if (s == null || !d.getTargetKey().equals(s.getScreenKey() + "|" + c.getUrlNorm())) {
                    continue;
                }
                if ("EXCLUDE".equals(d.getAction())) {
                    it.remove();
                } else if ("OVERRIDE".equals(d.getAction()) || "ADD".equals(d.getAction())) {
                    String key = str(value(d), "methodKey");
                    MethodFact m = be.handlers().stream().filter(x -> x.getMethodKey().equals(key)).findFirst().orElse(null);
                    if (m == null) {
                        continue;
                    }
                    c.setTargetMethodId(m.getMethodId());
                    c.setMatchStatus("MATCHED");
                    c.setMatchRule("MANUAL");
                    c.setConfidence("HIGH");
                    c.setCandidatesJson(null);
                }
                applied.add(d);
            }
        }
    }

    public void applyMenuScreens(List<MenuScreenFact> rows, List<ScreenFact> screens) {
        for (UserDecision d : of("MENU_SCREEN")) {
            String[] k = d.getTargetKey().split("\\|", 2);
            if (k.length < 2) {
                continue;
            }
            ScreenFact s = screens.stream().filter(x -> x.getScreenKey().equals(k[1])).findFirst().orElse(null);
            if (s == null) {
                continue;
            }
            MenuScreenFact row = rows.stream().filter(r -> r.getMenuId().equals(k[0]) && r.getScreenId() == s.getScreenId())
                    .findFirst().orElse(null);
            Map<String, Object> v = value(d);
            switch (d.getAction()) {
                case "EXCLUDE" -> {
                    if (row != null) {
                        rows.remove(row);
                        applied.add(d);
                    }
                }
                case "ADD" -> {
                    if (row == null) {
                        row = new MenuScreenFact();
                        row.setMenuId(k[0]);
                        row.setScreenId(s.getScreenId());
                        row.setReachType(str(v, "reachType") == null ? "NAVIGATE" : str(v, "reachType"));
                        row.setDepth(1);
                        row.setConfidence("HIGH");
                        row.setDisplayOrder((int) rows.stream().filter(r -> r.getMenuId().equals(k[0])).count() + 1);
                        rows.add(row);
                    }
                    row.setMapSource("MANUAL");
                    applied.add(d);
                }
                case "OVERRIDE" -> {
                    if (row != null) {
                        if (str(v, "reachType") != null) {
                            row.setReachType(str(v, "reachType"));
                        }
                        row.setMapSource("MANUAL");
                        applied.add(d);
                    }
                }
                default -> {
                    if (row != null) {
                        applied.add(d);
                    }
                }
            }
        }
    }

    public void applyMenuPrograms(List<MenuProgramFact> rows) {
        for (UserDecision d : of("MENU_PROGRAM")) {
            String[] k = d.getTargetKey().split("\\|", 2);
            if (k.length < 2) {
                continue;
            }
            List<MenuProgramFact> hit = rows.stream().filter(r -> r.getMenuId().equals(k[0])
                    && (k[1].equals(r.getControllerName()) || k[1].equals(r.getControllerFqn()))).toList();
            Map<String, Object> v = value(d);
            switch (d.getAction()) {
                case "EXCLUDE" -> {
                    if (!hit.isEmpty()) {
                        rows.removeAll(hit);
                        applied.add(d);
                    }
                }
                case "OVERRIDE" -> {
                    for (MenuProgramFact r : hit) {
                        if (str(v, "roleType") != null) {
                            r.setRoleType(str(v, "roleType"));
                        }
                        if (str(v, "note") != null) {
                            r.setNote(Texts.cut(str(v, "note"), 500));
                        }
                    }
                    if (!hit.isEmpty()) {
                        applied.add(d);
                    }
                }
                case "ADD" -> {
                    MenuProgramFact r = new MenuProgramFact();
                    r.setMenuId(k[0]);
                    r.setRoleType(str(v, "roleType") == null ? "CALL" : str(v, "roleType"));
                    r.setControllerName(Texts.simpleName(k[1]));
                    r.setControllerFqn(k[1]);
                    r.setServiceName(str(v, "serviceName"));
                    r.setServiceImplName(str(v, "serviceImplName"));
                    Object mappers = v.get("mappers");
                    if (mappers instanceof List<?> l && !l.isEmpty()) {
                        List<String> names = l.stream().map(String::valueOf).toList();
                        r.setMapperListJson(JsonUtil.toJson(names));
                        r.setMapperText(String.join("\n", names));
                    }
                    r.setMapStatus("MAPPED");
                    r.setNote("수동 추가");
                    rows.add(r);
                    applied.add(d);
                }
                default -> {
                    if (!hit.isEmpty()) {
                        applied.add(d);
                    }
                }
            }
        }
        // renumber per menu
        Map<String, Integer> seq = new java.util.HashMap<>();
        for (MenuProgramFact r : rows) {
            r.setRowSeq(seq.merge(r.getMenuId(), 1, Integer::sum));
        }
    }

    public void applyLocators(List<ElementFact> elements, Map<Long, ScreenFact> screens) {
        for (UserDecision d : of("ELEMENT_LOCATOR")) {
            String loc = str(value(d), "locator");
            for (ElementFact e : elements) {
                ScreenFact s = screens.get(e.getScreenId());
                if (s != null && d.getTargetKey().equals(s.getScreenKey() + "|" + e.getElementKey()) && loc != null) {
                    e.setLocator(Texts.cut(loc, 1000));
                    applied.add(d);
                }
            }
        }
    }

    /** FE-060 for decisions that found no target. */
    public List<UserDecision> report(IssueCollector issues) {
        List<UserDecision> missing = new ArrayList<>();
        for (UserDecision d : decisions) {
            if (!applied.contains(d)) {
                missing.add(d);
                issues.info(ErrorCode.FE_060, "확정 결정의 대상이 이번 RUN에 없음: " + d.getTargetKind() + " " + d.getAction(),
                        null, null, Texts.cut(d.getTargetKind() + ":" + d.getTargetKey(), 1000));
            }
        }
        return missing;
    }
}
