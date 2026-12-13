package com.testmanager.analyzer.frontend.report;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.testmanager.analyzer.frontend.menu.FileMenuSource;
import com.testmanager.analyzer.frontend.model.MenuProgramFact;
import com.testmanager.analyzer.frontend.model.MenuScreenFact;
import com.testmanager.analyzer.frontend.model.ScreenFact;

/**
 * Compares the analysis result with the 표1·표2 the business owners wrote (design 13.3): per menu,
 * 일치 / 누락 / 추가 of screens (표1, "folder/ A[L], B[R]" notation) and controllers (표2), plus overall
 * recall and precision. The gold file is a CSV with a 메뉴ID column and a 화면(JSP) and/or Controller
 * column (other columns are ignored; a menu may span several rows).
 */
public final class GoldSetComparator {

    private static final Pattern FOLDER = Pattern.compile("^\\s*([^\\s]+/)\\s+(.*)$");
    private static final Pattern NAME = Pattern.compile("([A-Za-z0-9_$.-]+)\\s*(?:\\[[^\\]]*\\])?");

    public record Diff(String menuId, Set<String> matched, Set<String> missing, Set<String> extra) {
    }

    public record Result(List<Diff> screens, List<Diff> programs, Score screenScore, Score programScore) {
    }

    public record Score(int matched, int missing, int extra) {
        public double recall() {
            return matched + missing == 0 ? 1.0 : (double) matched / (matched + missing);
        }

        public double precision() {
            return matched + extra == 0 ? 1.0 : (double) matched / (matched + extra);
        }
    }

    private GoldSetComparator() {
    }

    /** Gold sets read from the CSV: menuId → screen keys ("folder/File") and menuId → controller names. */
    public record Gold(Map<String, Set<String>> screens, Map<String, Set<String>> controllers) {
    }

    public static Gold readGold(String csvText) {
        List<List<String>> rows = FileMenuSource.csv(csvText);
        Map<String, Set<String>> screens = new LinkedHashMap<>();
        Map<String, Set<String>> ctls = new LinkedHashMap<>();
        if (rows.isEmpty()) {
            return new Gold(screens, ctls);
        }
        List<String> head = rows.get(0).stream().map(h -> h.replace("﻿", "").replaceAll("\\s+", "")).toList();
        int menuCol = find(head, "메뉴ID", "MENU_ID", "menuId");
        int screenCol = find(head, "화면(JSP)", "화면", "SCREENS", "screens");
        int ctlCol = find(head, "Controller", "CONTROLLER", "컨트롤러");
        if (menuCol < 0) {
            throw new IllegalArgumentException("정답 기준 CSV에 메뉴ID 열이 없습니다");
        }
        String menu = null;
        for (List<String> r : rows.subList(1, rows.size())) {
            String id = cell(r, menuCol);
            if (!id.isBlank()) {
                menu = id.trim();
            }
            if (menu == null) {
                continue;
            }
            if (screenCol >= 0) {
                screens.computeIfAbsent(menu, k -> new LinkedHashSet<>()).addAll(parseScreens(cell(r, screenCol)));
            }
            if (ctlCol >= 0) {
                String c = cell(r, ctlCol).replace("*", "").trim();
                if (!c.isEmpty() && !c.contains("없음") && !c.equals("-")) {
                    ctls.computeIfAbsent(menu, k -> new LinkedHashSet<>()).add(c.replaceAll("\\s.*$", ""));
                } else {
                    ctls.computeIfAbsent(menu, k -> new LinkedHashSet<>());
                }
            }
        }
        return new Gold(screens, ctls);
    }

    /** "cosy/restde/ RestdeList[L], RestdeRegist[R]" (several lines allowed) → {"cosy/restde/RestdeList", ...}. */
    public static Set<String> parseScreens(String text) {
        Set<String> out = new LinkedHashSet<>();
        if (text == null) {
            return out;
        }
        for (String line : text.split("\\r?\\n")) {
            if (line.isBlank() || line.replaceAll("[\\s()/]", "").isEmpty()) {
                continue;
            }
            String folder = "";
            String names = line;
            Matcher fm = FOLDER.matcher(line);
            if (fm.matches()) {
                folder = fm.group(1);
                names = fm.group(2);
            }
            for (String part : names.split(",")) {
                String p = part.replaceAll("→.*$", "").trim();
                Matcher nm = NAME.matcher(p);
                if (!p.isEmpty() && nm.lookingAt()) {
                    out.add(folder + nm.group(1).replaceAll("\\.jsp$", ""));
                }
            }
        }
        return out;
    }

    public static Result compare(Gold gold, List<ScreenFact> screens, List<MenuScreenFact> menuScreens, List<MenuProgramFact> programs) {
        Map<Long, ScreenFact> byId = MenuScreenReport.index(screens);
        Map<String, Set<String>> actualScreens = new LinkedHashMap<>();
        for (MenuScreenFact r : menuScreens) {
            ScreenFact s = byId.get(r.getScreenId());
            if (s != null) {
                actualScreens.computeIfAbsent(r.getMenuId(), k -> new TreeSet<>())
                        .add((s.getFolderPath() == null ? "" : s.getFolderPath()) + s.getFileName());
            }
        }
        Map<String, Set<String>> actualCtls = new LinkedHashMap<>();
        for (MenuProgramFact p : programs) {
            if (p.getControllerName() != null && !"NONE".equals(p.getRoleType())) {
                actualCtls.computeIfAbsent(p.getMenuId(), k -> new TreeSet<>()).add(p.getControllerName());
            }
        }
        List<Diff> sd = diff(gold.screens(), actualScreens);
        List<Diff> pd = diff(gold.controllers(), actualCtls);
        return new Result(sd, pd, score(sd), score(pd));
    }

    private static List<Diff> diff(Map<String, Set<String>> gold, Map<String, Set<String>> actual) {
        List<Diff> out = new ArrayList<>();
        for (Map.Entry<String, Set<String>> e : gold.entrySet()) {
            Set<String> act = actual.getOrDefault(e.getKey(), Set.of());
            Set<String> matched = new TreeSet<>();
            Set<String> missing = new TreeSet<>();
            Set<String> extra = new TreeSet<>(act);
            for (String g : e.getValue()) {
                String hit = act.stream().filter(a -> same(a, g)).findFirst().orElse(null);
                if (hit != null) {
                    matched.add(g);
                    extra.remove(hit);
                } else {
                    missing.add(g);
                }
            }
            out.add(new Diff(e.getKey(), matched, missing, extra));
        }
        return out;
    }

    /** Result of a flat comparison (system gold items: menus, screens, URLs, APIs). */
    public record KeyDiff(Set<String> matched, Set<String> missing, Set<String> extra) {
        public Score score() {
            return new Score(matched.size(), missing.size(), extra.size());
        }
    }

    /**
     * Flat comparison of gold keys with actual keys (TB_SYS_GOLD_ITEM vs a RUN): the same suffix rule as the menu
     * comparison, so a gold "faq/FaqMngList" matches "cobz/faq/FaqMngList".
     */
    public static KeyDiff compareKeys(java.util.Collection<String> gold, java.util.Collection<String> actual) {
        Set<String> matched = new TreeSet<>();
        Set<String> missing = new TreeSet<>();
        Map<String, String> left = new LinkedHashMap<>();
        for (String a : actual) {
            left.put(a.toLowerCase(), a);
        }
        for (String g : new LinkedHashSet<>(gold)) {
            String exact = left.remove(g.toLowerCase());
            if (exact != null) {
                matched.add(g);
                continue;
            }
            String hit = left.values().stream().filter(a -> same(a, g)).findFirst().orElse(null);
            if (hit != null) {
                matched.add(g);
                left.remove(hit.toLowerCase());
            } else {
                missing.add(g);
            }
        }
        return new KeyDiff(matched, missing, new TreeSet<>(left.values()));
    }

    /** Gold entries may omit the folder or the type mark: compare by suffix, case-insensitive. */
    private static boolean same(String actual, String gold) {
        String a = actual.toLowerCase();
        String g = gold.toLowerCase();
        return a.equals(g) || a.endsWith("/" + g) || g.endsWith("/" + a);
    }

    private static Score score(List<Diff> diffs) {
        int m = 0;
        int mi = 0;
        int ex = 0;
        for (Diff d : diffs) {
            m += d.matched().size();
            mi += d.missing().size();
            ex += d.extra().size();
        }
        return new Score(m, mi, ex);
    }

    public static String markdown(Result r) {
        StringBuilder sb = new StringBuilder("# 정답 기준 비교 (gold-diff)\n\n");
        sb.append(String.format("| 구분 | 일치 | 누락 | 추가 | 재현율 | 정밀도 |%n|---|---:|---:|---:|---:|---:|%n"));
        line(sb, "표1 화면", r.screenScore());
        line(sb, "표2 Controller", r.programScore());
        section(sb, "표1 메뉴-화면 차이", r.screens());
        section(sb, "표2 메뉴-프로그램 차이", r.programs());
        return sb.toString();
    }

    private static void line(StringBuilder sb, String name, Score s) {
        sb.append(String.format("| %s | %d | %d | %d | %.1f%% | %.1f%% |%n", name, s.matched(), s.missing(), s.extra(), s.recall() * 100,
                s.precision() * 100));
    }

    private static void section(StringBuilder sb, String title, List<Diff> diffs) {
        List<Diff> bad = diffs.stream().filter(d -> !d.missing().isEmpty() || !d.extra().isEmpty()).toList();
        sb.append("\n## ").append(title).append("\n\n");
        if (bad.isEmpty()) {
            sb.append(diffs.isEmpty() ? "(비교 대상 없음)\n" : "차이 없음\n");
            return;
        }
        sb.append("| 메뉴ID | 누락 | 추가 |\n|---|---|---|\n");
        for (Diff d : bad) {
            sb.append("| ").append(d.menuId()).append(" | ").append(String.join(", ", d.missing())).append(" | ")
                    .append(String.join(", ", d.extra())).append(" |\n");
        }
    }

    private static int find(List<String> head, String... names) {
        for (String n : names) {
            int i = head.indexOf(n.replaceAll("\\s+", ""));
            if (i >= 0) {
                return i;
            }
        }
        return -1;
    }

    private static String cell(List<String> r, int i) {
        return i < r.size() && r.get(i) != null ? r.get(i) : "";
    }
}
