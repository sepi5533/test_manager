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

/**
 * Reads one requirement definition document (Markdown) into one requirement row: the backend program documents
 * ({Program}_pgm_request.md, "화면-프로그램 매핑 요약" table with 메뉴ID / 메뉴경로 / 진입 URL) and the frontend screen
 * documents ({MENU_ID}_screen_request.md, *_common_request.md, "화면 목록" table with 화면 ID / 메뉴 경로 / 요청 URL).
 * The detailed requirements (table rows starting with "| REQ-") are counted per type, not loaded one by one: the
 * document is the unit linked to scenarios: a backend document by its controller class name and entry URLs (not by
 * menu ID: a program shared by a menu is not the program of every flow of that menu), a frontend document by menu ID,
 * requested URLs and JSP file names.
 */
public final class ReqDocParser {

    public static final String BACKEND = "BACKEND";
    public static final String FRONTEND = "FRONTEND";

    private static final Pattern MENU_ID = Pattern.compile("(?<![A-Za-z0-9_])[A-Z][A-Z0-9]{1,5}_\\d{6}(?![0-9])");
    private static final Pattern REQ_ROW = Pattern.compile("^\\|\\s*(REQ-([A-Z]+)-[^|\\s]+)\\s*\\|");
    private static final Pattern URL = Pattern.compile("/[A-Za-z0-9_./-]+\\.(?:do|jsp|json|action|ajax)|/api/[A-Za-z0-9_./{}-]+");
    private static final Pattern JSP = Pattern.compile("([A-Za-z0-9_]+\\.jsp)\\b");
    private static final Pattern CHAPTER_NO = Pattern.compile("^\\d+(?:\\.\\d+)*\\s+");
    private static final Pattern SUFFIX = Pattern.compile("_(?:pgm|screen)?_?request$", Pattern.CASE_INSENSITIVE);
    private static final int PATTERN_MAX = 1000;

    private ReqDocParser() {
    }

    /** One document read out: reqId is BE-{program} / FE-{menu or screen}. */
    public record Doc(String reqId, String key, String name, String bizArea, String relPath, List<String> menuIds, List<String> urls, List<String> jsps,
                      String matchPattern, int detailCount, Map<String, Integer> detailByType, String priority, String desc) {
    }

    /**
     * @param scope   BACKEND or FRONTEND
     * @param relPath path below the definitions folder, "/" separated ("2.9 준법활동 관리 (관리부서)/EdcSrch_pgm_request.md")
     */
    public static Doc parse(String scope, String relPath, String text) {
        String rel = relPath.replace('\\', '/');
        String file = rel.substring(rel.lastIndexOf('/') + 1);
        String key = SUFFIX.matcher(file.replaceFirst("\\.[^.]+$", "")).replaceFirst("");
        boolean be = BACKEND.equals(scope);
        String chapter = rel.contains("/") ? rel.substring(0, rel.indexOf('/')) : null;
        String bizArea = chapter == null ? null : CHAPTER_NO.matcher(chapter).replaceFirst("").strip();

        List<String> lines = text == null ? List.of() : text.lines().toList();
        String heading = lines.stream().filter(l -> l.startsWith("# ")).findFirst().map(l -> l.substring(2).strip()).orElse(key);

        Set<String> menus = new LinkedHashSet<>();
        Set<String> urls = new LinkedHashSet<>();
        Set<String> jsps = new LinkedHashSet<>();
        List<String> menuNames = new ArrayList<>();
        String priority = null;
        if (!be) {
            Matcher m = MENU_ID.matcher(key);
            if (m.find()) {
                menus.add(m.group());
            }
        }
        for (Map<String, String> row : tableRows(lines, be ? "메뉴ID" : "화면 ID")) {
            for (String col : be ? List.of("메뉴ID", "메뉴경로") : List.of("화면 ID", "메뉴 경로")) {
                Matcher m = MENU_ID.matcher(row.getOrDefault(col, ""));
                while (m.find()) {
                    menus.add(m.group());
                }
            }
            Matcher u = URL.matcher(row.getOrDefault(be ? "진입 URL" : "요청 URL", ""));
            while (u.find()) {
                urls.add(u.group());
            }
            if (!be) {
                Matcher j = JSP.matcher(row.getOrDefault("JSP 파일", ""));
                while (j.find()) {
                    jsps.add("/" + j.group(1));
                }
            }
            String path = row.get(be ? "메뉴경로" : "메뉴 경로");
            if (be && path != null && !path.isBlank()) {
                String last = path.substring(path.lastIndexOf('>') + 1).strip();
                if (!last.isEmpty() && !menuNames.contains(last)) {
                    menuNames.add(last);
                }
            }
            priority = higher(priority, row.get("우선순위"));
        }

        Map<String, Integer> byType = new LinkedHashMap<>();
        Set<String> ids = new LinkedHashSet<>();
        for (String l : lines) {
            Matcher m = REQ_ROW.matcher(l);
            if (m.find() && ids.add(m.group(1))) {
                byType.merge(m.group(2), 1, Integer::sum);
            }
        }

        String name;
        if (be) {
            name = key + (menuNames.isEmpty() ? "" : " (" + String.join(", ", menuNames.subList(0, Math.min(3, menuNames.size())))
                    + (menuNames.size() > 3 ? " 외 " + (menuNames.size() - 3) : "") + ")");
        } else {
            int dash = heading.lastIndexOf('—');
            name = dash >= 0 ? heading.substring(dash + 1).strip() : heading;
        }

        List<String> parts = new ArrayList<>();
        if (be) {
            parts.add("." + key + "Controller");
        } else {
            parts.addAll(menus);
            parts.addAll(jsps);
        }
        parts.addAll(urls);
        StringBuilder pat = new StringBuilder();
        for (String p : parts) {
            if (pat.length() + p.length() + 1 > PATTERN_MAX) {
                break;
            }
            pat.append(pat.length() == 0 ? "" : "|").append(p);
        }

        StringBuilder desc = new StringBuilder();
        desc.append(be ? "백엔드 프로그램 정의서" : "화면 정의서").append(" · 세부 요구사항 ").append(ids.size()).append("건");
        if (!byType.isEmpty()) {
            desc.append(" (");
            byType.forEach((k, v) -> desc.append(desc.charAt(desc.length() - 1) == '(' ? "" : " · ").append(k).append(' ').append(v));
            desc.append(')');
        }
        if (!menus.isEmpty()) {
            desc.append(" · 메뉴 ").append(String.join(", ", menus));
        }
        if (!urls.isEmpty()) {
            desc.append(" · URL ").append(String.join(", ", urls));
        }
        String d = desc.length() > 4000 ? desc.substring(0, 3999) + "…" : desc.toString();
        return new Doc((be ? "BE-" : "FE-") + key, key, cut(name, 500), cut(bizArea, 200), rel, List.copyOf(menus), List.copyOf(urls), List.copyOf(jsps),
                pat.isEmpty() ? null : pat.toString(), ids.size(), byType, priority, d);
    }

    /** True when the file name matches one of the patterns ("*" any run, "?" one character, "|" or "," between patterns). */
    public static boolean matches(String fileName, String patterns) {
        if (patterns == null || patterns.isBlank()) {
            return fileName.toLowerCase(Locale.ROOT).endsWith(".md");
        }
        String f = fileName.toLowerCase(Locale.ROOT);
        for (String p : patterns.split("[|,]")) {
            String g = p.strip().toLowerCase(Locale.ROOT);
            if (g.isEmpty()) {
                continue;
            }
            StringBuilder re = new StringBuilder();
            for (char c : g.toCharArray()) {
                re.append(c == '*' ? ".*" : c == '?' ? "." : Pattern.quote(String.valueOf(c)));
            }
            if (f.matches(re.toString())) {
                return true;
            }
        }
        return false;
    }

    public static String defaultPattern(String scope) {
        return BACKEND.equals(scope) ? "*_pgm_request.md" : "*_screen_request.md|*_common_request.md";
    }

    /** Rows of every Markdown table whose header has the given column, as header → cell. */
    static List<Map<String, String>> tableRows(List<String> lines, String column) {
        List<Map<String, String>> out = new ArrayList<>();
        for (int i = 0; i + 1 < lines.size(); i++) {
            String h = lines.get(i).strip();
            if (!h.startsWith("|") || !lines.get(i + 1).strip().matches("^\\|[\\s:|-]+\\|?$")) {
                continue;
            }
            List<String> head = cells(h);
            if (!head.contains(column)) {
                continue;
            }
            int j = i + 2;
            for (; j < lines.size() && lines.get(j).strip().startsWith("|"); j++) {
                List<String> v = cells(lines.get(j).strip());
                Map<String, String> row = new LinkedHashMap<>();
                for (int k = 0; k < head.size(); k++) {
                    row.put(head.get(k), k < v.size() ? v.get(k) : "");
                }
                out.add(row);
            }
            i = j - 1;
        }
        return out;
    }

    private static List<String> cells(String line) {
        String s = line.strip();
        if (s.startsWith("|")) {
            s = s.substring(1);
        }
        if (s.endsWith("|")) {
            s = s.substring(0, s.length() - 1);
        }
        List<String> out = new ArrayList<>();
        for (String c : s.split("\\|", -1)) {
            out.add(c.strip().replace("`", ""));
        }
        return out;
    }

    private static String higher(String cur, String v) {
        if (v == null) {
            return cur;
        }
        String x = v.strip();
        int r = rank(x);
        if (r == 0) {
            return cur;
        }
        return cur == null || r > rank(cur) ? x : cur;
    }

    private static int rank(String p) {
        return switch (p) {
            case "상" -> 3;
            case "중" -> 2;
            case "하" -> 1;
            default -> 0;
        };
    }

    private static String cut(String s, int n) {
        return s == null ? null : s.length() > n ? s.substring(0, n) : s;
    }
}
