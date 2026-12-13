package com.testmanager.analyzer.system.doc;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.testmanager.analyzer.frontend.menu.FileMenuSource;

/**
 * Gold items (TB_SYS_GOLD_ITEM) from a CSV the person wrote, or read out of a screen analysis document's text
 * (system_info_manager 6.8, e.g. screen_analize.pdf): the screen list rows "No 메뉴ID 중메뉴 > 화면메뉴 URL", the JSP
 * appendix rows "No 폴더 파일.jsp 유형 화면명" under "A.n 모듈 — 이름", and the counts its summary states.
 */
public final class GoldItems {

    public static final List<String> KINDS = List.of("MENU", "SCREEN", "URL", "API");
    private static final Pattern MENU_ROW = Pattern.compile("^\\d{1,4}\\s+([A-Z][A-Z0-9]{1,9}_\\d{3,10})\\b\\s*(.*)$");
    private static final Pattern URL = Pattern.compile("(/[A-Za-z0-9_./-]+\\.(?:do|action|json|jsp)|/[A-Za-z0-9_-]+(?:/[A-Za-z0-9_{}.-]+)+)");
    private static final Pattern APPENDIX = Pattern.compile("^A\\.\\d+\\s+([A-Za-z0-9_./-]+)\\s*[—–-]");
    private static final Pattern JSP_ROW = Pattern.compile("^\\d{1,5}\\s+(\\S+)\\s+([A-Za-z0-9_$.-]+)\\.jsp\\b\\s*(.*)$");
    private static final Pattern STATED = Pattern.compile("(화면메뉴|화면\\(JSP\\)|기능 자원\\(URL\\)|메뉴)\\s*(\\d[\\d,]*)\\s*개?");

    public record Item(String kind, String key, String name, String parent, Map<String, Object> attr) {
    }

    /** Items plus what the document says about itself (stated counts) and lines it could not read. */
    public record Parsed(List<Item> items, Map<String, Integer> stated, List<String> problems) {
    }

    private GoldItems() {
    }

    // ------------------------------------------------------------ CSV

    /** CSV with ITEM_KIND, ITEM_KEY and optional ITEM_NAME, PARENT_KEY (Korean headers 유형·키·이름·상위 accepted). */
    public static Parsed fromCsv(String text) {
        List<List<String>> rows = FileMenuSource.csv(text);
        List<Item> items = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        if (rows.isEmpty()) {
            return new Parsed(items, Map.of(), List.of("빈 파일입니다"));
        }
        List<String> head = rows.get(0).stream().map(h -> h.replace("﻿", "").strip().toUpperCase(Locale.ROOT)).toList();
        int kind = find(head, "ITEM_KIND", "KIND", "유형");
        int key = find(head, "ITEM_KEY", "KEY", "키");
        int name = find(head, "ITEM_NAME", "NAME", "이름");
        int parent = find(head, "PARENT_KEY", "PARENT", "상위");
        if (kind < 0 || key < 0) {
            throw new IllegalArgumentException("정답 목록 CSV에는 ITEM_KIND, ITEM_KEY 열이 필요합니다");
        }
        Set<String> seen = new LinkedHashSet<>();
        for (int i = 1; i < rows.size(); i++) {
            List<String> r = rows.get(i);
            String k = cell(r, kind).toUpperCase(Locale.ROOT);
            String v = cell(r, key);
            if (k.isEmpty() && v.isEmpty()) {
                continue;
            }
            if (!KINDS.contains(k)) {
                problems.add((i + 1) + "행: ITEM_KIND는 " + KINDS + " 중 하나입니다 (" + k + ")");
                continue;
            }
            if (v.isEmpty() || v.length() > 1000) {
                problems.add((i + 1) + "행: ITEM_KEY가 비었거나 너무 깁니다");
                continue;
            }
            if (seen.add(k + "|" + v)) {
                items.add(new Item(k, v, blank(cell(r, name)), blank(cell(r, parent)), Map.of()));
            }
        }
        return new Parsed(items, Map.of(), problems);
    }

    // ------------------------------------------------------------ screen analysis document

    public static Parsed fromScreenDoc(String text) {
        List<String> lines = List.of(text.replace("\r\n", "\n").split("\n"));
        List<Item> items = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        // the table of contents repeats the headings: take the last occurrence
        int menuStart = last(lines, "4. 화면 목록");
        int menuEnd = last(lines, "5. 화면별");
        int appendix = last(lines, "부록 A");
        if (menuStart < 0) {
            menuStart = 0;
        }
        if (menuEnd <= menuStart) {
            menuEnd = appendix > menuStart ? appendix : lines.size();
        }
        // menus: "12 COM_020203 메뉴권한 > 메뉴관리 /cosy/menu/listAll.do", the name / URL may wrap to the next line
        Set<String> seen = new LinkedHashSet<>();
        for (int i = menuStart; i < menuEnd; i++) {
            Matcher m = MENU_ROW.matcher(lines.get(i).strip());
            if (!m.matches()) {
                continue;
            }
            String id = m.group(1);
            String rest = m.group(2);
            if (rest.isBlank() && i + 1 < menuEnd && !MENU_ROW.matcher(lines.get(i + 1).strip()).matches()) {
                rest = lines.get(i + 1).strip();
            }
            Matcher u = URL.matcher(rest);
            String url = u.find() ? u.group(1) : null;
            String name = (url == null ? rest : rest.substring(0, rest.indexOf(url))).replaceAll("\\(\\s*/\\s*\\)", "").strip();
            String parent = null;
            int gt = name.lastIndexOf('>');
            if (gt > 0) {
                parent = name.substring(0, gt).strip();
                name = name.substring(gt + 1).strip();
            }
            if (seen.add("MENU|" + id)) {
                Map<String, Object> attr = new LinkedHashMap<>();
                if (url != null) {
                    attr.put("url", url);
                }
                items.add(new Item("MENU", id, blank(name), parent, attr));
                if (url != null && seen.add("URL|" + url)) {
                    items.add(new Item("URL", url, blank(name), id, Map.of()));
                }
            }
        }
        // JSP appendix: "A.1 cobz — 공통업무" then "1 faq FaqMngList.jsp 목록 FAQ관리 목록 (COM_930402)"
        if (appendix >= 0) {
            String module = null;
            for (int i = appendix; i < lines.size(); i++) {
                String l = lines.get(i).strip();
                Matcher a = APPENDIX.matcher(l);
                if (a.find()) {
                    module = a.group(1);
                    continue;
                }
                Matcher j = JSP_ROW.matcher(l);
                if (!j.matches()) {
                    continue;
                }
                String folder = j.group(1);
                String key = (module == null ? "" : module + "/") + ("-".equals(folder) || ".".equals(folder) ? "" : folder + "/") + j.group(2);
                key = key.replaceAll("/{2,}", "/");
                if (seen.add("SCREEN|" + key)) {
                    Map<String, Object> attr = new LinkedHashMap<>();
                    Matcher menus = Pattern.compile("[A-Z][A-Z0-9]{1,9}_\\d{3,10}").matcher(j.group(3));
                    List<String> ids = new ArrayList<>();
                    while (menus.find()) {
                        ids.add(menus.group());
                    }
                    if (!ids.isEmpty()) {
                        attr.put("menus", ids);
                    }
                    String desc = j.group(3).replaceAll("\\([^)]*\\)\\s*$", "").strip();
                    items.add(new Item("SCREEN", key, blank(desc), module, attr));
                }
            }
        }
        Map<String, Integer> stated = new LinkedHashMap<>();
        for (String l : lines.subList(0, Math.min(lines.size(), 200))) {
            Matcher s = STATED.matcher(l);
            while (s.find()) {
                String label = switch (s.group(1)) {
                    case "화면메뉴" -> "MENU";
                    case "화면(JSP)" -> "SCREEN";
                    case "기능 자원(URL)" -> "RESOURCE_URL";
                    default -> "ALL_MENU";
                };
                stated.putIfAbsent(label, Integer.parseInt(s.group(2).replace(",", "")));
            }
        }
        if (items.isEmpty()) {
            problems.add("화면 목록(메뉴ID 행)이나 JSP 목록을 찾지 못했습니다. ITEM_KIND, ITEM_KEY 열의 CSV로 등록하세요");
        }
        return new Parsed(items, stated, problems);
    }

    // ------------------------------------------------------------ helpers

    private static int last(List<String> lines, String prefix) {
        for (int i = lines.size() - 1; i >= 0; i--) {
            if (lines.get(i).strip().startsWith(prefix)) {
                return i;
            }
        }
        return -1;
    }

    private static int find(List<String> head, String... names) {
        for (String n : names) {
            int i = head.indexOf(n.toUpperCase(Locale.ROOT));
            if (i >= 0) {
                return i;
            }
        }
        return -1;
    }

    private static String cell(List<String> r, int i) {
        return i < 0 || i >= r.size() || r.get(i) == null ? "" : r.get(i).strip();
    }

    private static String blank(String s) {
        return s == null || s.isBlank() ? null : s.length() > 500 ? s.substring(0, 500) : s;
    }
}
