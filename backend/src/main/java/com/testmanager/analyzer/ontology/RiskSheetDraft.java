package com.testmanager.analyzer.ontology;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import com.testmanager.analyzer.common.Texts;

/**
 * The transactions of a new risk table workbook: those of the workbook in use with all people wrote, then every other one, or a choice
 * evenly over the proposed impact and the menus. Their names and what they do are put together from menus, buttons, addresses and tables: a draft.
 */
final class RiskSheetDraft {

    private static final Pattern HANGUL = Pattern.compile("[가-힣]");
    private static final Pattern HTTP = Pattern.compile("[A-Z]+ /\\S.*", Pattern.DOTALL);
    /** Last word of an address → what the transaction does. */
    private static final Map<String, String> VERBS = new LinkedHashMap<>();
    static {
        String[] l = {"delete", "삭제", "remove", "삭제", "save", "저장", "update", "수정", "create", "등록", "register", "등록", "insert", "등록", "submit", "제출", "confirm", "확정", "approve", "승인", "reject", "반려", "return", "반려", "remind", "알림",
                "process", "처리", "upload", "파일 올리기", "download", "파일 내려받기", "export", "내보내기", "excel", "엑셀 내려받기", "search", "검색", "list", "목록 조회", "detail", "상세 조회", "calculate", "계산", "copy", "복사", "cancel", "취소", "sync", "동기화", "close",
                "마감", "open", "열기", "send", "발송", "review", "검토", "new", "등록", "add", "추가"};
        for (int i = 0; i < l.length; i += 2) {
            VERBS.put(l[i], l[i + 1]);
        }
    }

    /** Called from more screens than this: the first of them says little about what it is. */
    private static final int SHARED = 3;
    private static final String COMMON = "공통 기능";
    private static final Pattern SCREENS = Pattern.compile(" \\(\\d+개 화면\\)$");

    /** A flow that can be rated. */
    record Candidate(String key, long flowId, String call, String proposed, String reason, FlowRisk.Size size, String title, String summary, String menu, String button) {
    }

    private RiskSheetDraft() {
    }

    static List<RiskSheetWriter.Row> rows(NamedParameterJdbcTemplate jdbc, String system, long be, Map<String, OntologyRiskService.Risk> risks, RiskSheet.Notes notes, int size) {
        Map<String, Candidate> all = candidates(jdbc, be, risks);
        List<RiskSheetWriter.Row> out = new ArrayList<>();
        Set<String> used = new HashSet<>();
        for (Map<String, String> n : notes.transactions()) {
            String call = n.getOrDefault("호출 주소", "");
            Candidate c = call.isEmpty() ? null : all.get(RiskSheetService.address(call));
            if (c == null || !used.add(c.key())) {
                continue; // gone since; it stays in the workbook in use
            }
            out.add(row(c, n, () -> ""));
        }
        List<Candidate> chosen = choose(all.values().stream().filter(c -> !used.contains(c.key())).toList(), size - out.size());
        Map<Long, String> tables = tables(jdbc, be, chosen);
        chosen.stream().sorted(Comparator.comparing((Candidate c) -> menu(c)).thenComparing(Candidate::call)).forEach(c -> out.add(row(c, Map.of(), () -> tables.getOrDefault(c.flowId(), ""))));
        return out;
    }

    private static RiskSheetWriter.Row row(Candidate c, Map<String, String> n, java.util.function.Supplier<String> tables) {
        String level = RiskSheet.LEVELS.getOrDefault(n.getOrDefault("영향도", ""), "");
        return new RiskSheetWriter.Row(n.getOrDefault("메뉴", menu(c)), n.getOrDefault("거래", name(c)), n.getOrDefault("하는 일", n.isEmpty() ? what(c, tables.get()) : ""), level, n.getOrDefault("판단 이유", ""), n.getOrDefault("개인정보", ""),
                n.getOrDefault("사용 빈도", ""), n.getOrDefault("의견", ""), c.call(), c.proposed(), c.reason(), c.size());
    }

    // ------------------------------------------------------------------ the choice

    /** As many of each proposed impact as possible, in turn from each menu; the same analysis always gives the same choice. */
    static List<Candidate> choose(List<Candidate> from, int size) {
        Map<String, List<Candidate>> levels = new LinkedHashMap<>();
        for (String l : List.of("H", "M", "L")) {
            Map<String, List<Candidate>> groups = new TreeMap<>();
            from.stream().filter(c -> l.equals(c.proposed())).sorted(Comparator.comparing(RiskSheetDraft::rank).thenComparing(c -> c.key().hashCode()).thenComparing(Candidate::key))
                    .forEach(c -> groups.computeIfAbsent(group(c), k -> new ArrayList<>()).add(c));
            List<Candidate> turn = new ArrayList<>();
            for (int i = 0; groups.values().stream().anyMatch(g -> !g.isEmpty()); i++) {
                groups.values().stream().filter(g -> !g.isEmpty()).forEach(g -> turn.add(g.remove(0)));
            }
            turn.sort(Comparator.comparing(RiskSheetDraft::rank)); // stable
            levels.put(l, turn);
        }
        List<Candidate> out = new ArrayList<>();
        while (out.size() < size && levels.values().stream().anyMatch(l -> !l.isEmpty())) {
            for (List<Candidate> l : levels.values()) {
                if (!l.isEmpty() && out.size() < size) {
                    out.add(l.remove(0));
                }
            }
        }
        return out;
    }

    /** What the screens of one menu call comes first, then what no screen was found for, then what screens of many menus call. */
    private static int rank(Candidate c) {
        return c.menu().isEmpty() ? 1 : c.menu().startsWith(COMMON) ? 2 : 0;
    }

    private static String group(Candidate c) {
        return rank(c) > 0 ? area(c.call()) : SCREENS.matcher(c.menu().split(" > ")[0]).replaceFirst("");
    }

    /** First part of the address that says what it is about. */
    private static String area(String call) {
        for (String p : call.split("[\\s,]+")[1].split("/")) {
            if (!p.isEmpty() && !p.matches("api|v\\d+|\\{.*")) {
                return p;
            }
        }
        return "/";
    }

    // ------------------------------------------------------------------ the texts

    private static String menu(Candidate c) {
        return c.menu().isEmpty() ? "(화면 연결을 찾지 못함) " + area(c.call()) : c.menu();
    }

    static String name(Candidate c) {
        if (HANGUL.matcher(c.title()).find()) {
            return c.title();
        }
        String[] menu = SCREENS.matcher(c.menu().replaceAll(" 외 \\d+곳$", "")).replaceFirst("").split(" > ");
        String about = rank(c) > 0 ? area(c.call()) : menu[menu.length - 1];
        return about + " " + (HANGUL.matcher(c.button()).find() && c.button().length() <= 20 ? "[" + c.button() + "]" : verb(c.call()));
    }

    /** One place, "the first and n more", or how many screens when there are many. */
    static String place(Set<String> menus) {
        if (menus.size() <= SHARED) {
            return menus.isEmpty() ? "" : menus.iterator().next() + (menus.size() > 1 ? " 외 " + (menus.size() - 1) + "곳" : "");
        }
        Set<String> tops = new TreeSet<>(menus.stream().map(m -> m.split(" > ")[0]).toList());
        return (tops.size() == 1 ? tops.iterator().next() : COMMON) + " (" + menus.size() + "개 화면)";
    }

    static String verb(String call) {
        String method = call.split(" ", 2)[0];
        String path = call.split("[\\s,]+")[1];
        String last = "";
        for (String p : path.split("/")) {
            last = p.isEmpty() || p.startsWith("{") ? last : p;
        }
        for (Map.Entry<String, String> v : VERBS.entrySet()) {
            if (last.equals(v.getKey()) || last.startsWith(v.getKey() + "-") || last.endsWith("-" + v.getKey())) {
                return v.getValue();
            }
        }
        return switch (method) {
            case "GET" -> "조회";
            case "DELETE" -> "삭제";
            case "PUT", "PATCH" -> "수정";
            default -> "처리";
        };
    }

    private static String what(Candidate c, String tables) {
        String s = HANGUL.matcher(c.summary()).find() ? c.summary() : tables;
        return Texts.cut(s.replaceAll("\\s+", " ").strip(), 300);
    }

    // ------------------------------------------------------------------ from the analysis

    /** Address → flow. An address of several flows cannot be told apart in a workbook and is left out. */
    private static Map<String, Candidate> candidates(NamedParameterJdbcTemplate jdbc, long be, Map<String, OntologyRiskService.Risk> risks) {
        MapSqlParameterSource p = new MapSqlParameterSource("be", be).addValue("fe", FlowRisk.screensOf(jdbc, be), java.sql.Types.NUMERIC);
        Map<Long, Set<String>> menus = new HashMap<>();
        Map<Long, Set<String>> buttons = new HashMap<>();
        jdbc.query("SELECT DISTINCT c.TARGET_METHOD_ID, m.MENU_GROUP_NAME, m.MID_MENU_NAME, m.MENU_NAME, NVL(e.DISPLAY_TEXT, e.LABEL_TEXT) FROM TB_FE_API_CALL c LEFT JOIN TB_FE_MENU_SCREEN s ON s.RUN_ID = c.RUN_ID AND s.SCREEN_ID = c.SCREEN_ID"
                + " LEFT JOIN TB_FE_MENU m ON m.RUN_ID = c.RUN_ID AND m.MENU_ID = s.MENU_ID LEFT JOIN TB_FE_EVENT v ON v.EVENT_ID = c.EVENT_ID LEFT JOIN TB_FE_ELEMENT e ON e.ELEMENT_ID = v.ELEMENT_ID AND e.ELEMENT_TYPE = 'BUTTON'"
                + " WHERE c.RUN_ID = :fe AND c.TARGET_METHOD_ID IS NOT NULL", p, rs -> {
            Set<String> path = new LinkedHashSet<>();
            for (int i = 2; i <= 4; i++) {
                if (rs.getString(i) != null && !rs.getString(i).isBlank()) {
                    path.add(rs.getString(i).strip());
                }
            }
            if (!path.isEmpty()) {
                menus.computeIfAbsent(rs.getLong(1), k -> new TreeSet<>()).add(String.join(" > ", path));
            }
            if (rs.getString(5) != null) {
                buttons.computeIfAbsent(rs.getLong(1), k -> new TreeSet<>()).add(rs.getString(5).strip());
            }
        });
        Map<String, Candidate> out = new HashMap<>();
        Set<String> twice = new HashSet<>();
        jdbc.query("SELECT f.FLOW_KEY, f.FLOW_ID, NVL(f.HTTP_METHOD, f.ENTRY_TYPE) || ' ' || f.URL_PATH, f.ENTRY_METHOD_ID, a.FLOW_TITLE, DBMS_LOB.SUBSTR(a.FLOW_SUMMARY, 500, 1) FROM TB_ANALYSIS_FLOW f"
                + " LEFT JOIN TB_AI_FLOW_SUMMARY a ON a.FLOW_ID = f.FLOW_ID WHERE f.RUN_ID = :be ORDER BY f.FLOW_ID", p, rs -> {
            OntologyRiskService.Risk r = risks.get(rs.getString(1));
            String call = rs.getString(3);
            if (r == null || !HTTP.matcher(call).matches()) {
                return;
            }
            Set<String> b = buttons.getOrDefault(rs.getLong(4), Set.of());
            Candidate c = new Candidate(r.key(), rs.getLong(2), call, r.proposed(), text(r.reason()), r.size(), text(rs.getString(5)), text(rs.getString(6)), place(menus.getOrDefault(rs.getLong(4), Set.of())), b.size() == 1 ? b.iterator().next() : "");
            if (out.put(RiskSheetService.address(call), c) != null) {
                twice.add(RiskSheetService.address(call));
            }
        });
        out.keySet().removeAll(twice);
        return out;
    }

    /** Flow → the tables it changes, or else reads; a few. Tables a fifth of all flows read (users, rights, codes) say nothing about one. */
    private static Map<Long, String> tables(NamedParameterJdbcTemplate jdbc, long be, List<Candidate> flows) {
        Map<Long, Set<String>> written = new HashMap<>();
        Map<Long, Set<String>> read = new HashMap<>();
        Set<String> common = new HashSet<>();
        if (!flows.isEmpty()) {
            common.addAll(jdbc.queryForList("SELECT u.TABLE_NAME FROM (SELECT DISTINCT FLOW_ID, SQL_STMT_ID, RUN_ID FROM RAW_METHOD_MATRIX WHERE RUN_ID = :be AND SQL_STMT_ID IS NOT NULL) x"
                    + " JOIN TB_SQL_TABLE_USE u ON u.SQL_STMT_ID = x.SQL_STMT_ID AND u.RUN_ID = x.RUN_ID WHERE u.ACCESS_TYPE = 'READ' GROUP BY u.TABLE_NAME"
                    + " HAVING COUNT(DISTINCT x.FLOW_ID) > 0.2 * (SELECT COUNT(*) FROM TB_ANALYSIS_FLOW WHERE RUN_ID = :be)", Map.of("be", be), String.class));
            boolean few = flows.size() <= 1000; // as many as Oracle takes in a list
            jdbc.query("SELECT DISTINCT x.FLOW_ID, u.TABLE_NAME, u.ACCESS_TYPE, s.STMT_TYPE FROM RAW_METHOD_MATRIX x JOIN TB_SQL_STMT s ON s.SQL_STMT_ID = x.SQL_STMT_ID JOIN TB_SQL_TABLE_USE u ON u.SQL_STMT_ID = x.SQL_STMT_ID AND u.RUN_ID = x.RUN_ID"
                    + " WHERE x.RUN_ID = :be" + (few ? " AND x.FLOW_ID IN (:f)" : ""), new MapSqlParameterSource("be", be).addValue("f", few ? flows.stream().map(Candidate::flowId).toList() : null), rs -> {
                boolean w = !"READ".equals(rs.getString(3));
                String how = Map.of("INSERT", "등록", "UPDATE", "수정", "DELETE", "삭제", "MERGE", "등록·수정").getOrDefault(rs.getString(4), "변경");
                (w ? written : read).computeIfAbsent(rs.getLong(1), k -> new TreeSet<>()).add(rs.getString(2) + (w ? "(" + how + ")" : ""));
            });
        }
        Map<Long, String> out = new HashMap<>();
        for (Candidate c : flows) {
            Set<String> w = written.get(c.flowId());
            Set<String> r = new TreeSet<>(read.getOrDefault(c.flowId(), Set.of()));
            r.removeAll(common);
            out.put(c.flowId(), w != null ? "바꾸는 테이블: " + some(w) : !r.isEmpty() ? "읽는 테이블: " + some(r) : read.containsKey(c.flowId()) ? "공통 테이블만 읽음" : "DB를 쓰지 않거나 확인하지 못함");
        }
        return out;
    }

    private static String some(Set<String> l) {
        return String.join(", ", l.stream().limit(4).toList()) + (l.size() > 4 ? " 외 " + (l.size() - 4) + "개" : "");
    }

    private static String text(String s) {
        return s == null ? "" : s;
    }
}
