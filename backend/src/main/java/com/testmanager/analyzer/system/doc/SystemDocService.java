package com.testmanager.analyzer.system.doc;

import static com.testmanager.analyzer.system.SysValues.bad;
import static com.testmanager.analyzer.system.SysValues.notFound;
import static com.testmanager.analyzer.system.SysValues.num;
import static com.testmanager.analyzer.system.SysValues.str;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.frontend.report.GoldSetComparator;
import com.testmanager.analyzer.system.SysValues;

/**
 * System documents and gold items (system_info_manager 6.8): business description and glossary (AI context),
 * reference documents (text extracted and kept), and the gold list compared with a RUN's result. Files are kept
 * under {workspace}/docs/{system}; the text is in TB_SYS_DOC.CONTENT_TEXT.
 */
@Service
public class SystemDocService {

    static final List<String> DOC_KINDS = List.of("BIZ_DESC", "GLOSSARY", "REFERENCE", "GOLD_SET");
    /** Characters of system context put into a prompt (all AI_USE_YN=Y documents together). */
    public static final int AI_CONTEXT_MAX = 3000;
    private static final int SAMPLE = 30;

    private final NamedParameterJdbcTemplate jdbc;
    private final AnalyzerProperties props;

    public SystemDocService(DataSource dataSource, AnalyzerProperties props) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.props = props;
    }

    // ------------------------------------------------------------ documents

    public List<Map<String, Object>> list(String code) {
        requireSystem(code);
        return jdbc.queryForList("SELECT D.DOC_ID, D.SYSTEM_CODE, D.DOC_KIND, D.TITLE, D.FILE_NAME, D.AI_USE_YN, D.REG_ID, D.REG_DT, D.MOD_ID, D.MOD_DT, "
                        + "DBMS_LOB.GETLENGTH(D.CONTENT_TEXT) AS TEXT_LEN, (SELECT COUNT(*) FROM TB_SYS_GOLD_ITEM G WHERE G.DOC_ID = D.DOC_ID) AS ITEMS "
                        + "FROM TB_SYS_DOC D WHERE D.SYSTEM_CODE = :c ORDER BY D.DOC_KIND, D.DOC_ID DESC", new MapSqlParameterSource("c", code))
                .stream().map(r -> view(r, false)).toList();
    }

    public Map<String, Object> get(String code, long docId) {
        Map<String, Object> v = view(row(code, docId), true);
        if ("GOLD_SET".equals(v.get("docKind"))) {
            v.put("itemCounts", itemCounts(docId));
        }
        return v;
    }

    /**
     * Registers a document: body {docKind, title, aiUseYn?, text?} with an optional file (txt·md·csv·docx·pdf). The
     * text is taken from the file, else from "text" (business description typed on the screen).
     */
    @Transactional
    public Map<String, Object> create(String code, Map<String, Object> body, byte[] file, String fileName, String user) {
        String u = SysValues.requireUser(user);
        requireSystem(code);
        String kind = SysValues.oneOf(body, "docKind", DOC_KINDS, "문서 종류");
        if (kind == null) {
            throw bad("문서 종류(docKind)가 필요합니다");
        }
        if ("GOLD_SET".equals(kind)) {
            throw bad("정답 목록은 정답 목록 등록(gold-set)으로 올립니다");
        }
        String title = SysValues.text(body, "title", 300, "제목");
        String text;
        if (file != null) {
            try {
                text = DocText.extract(file, fileName);
            } catch (IllegalArgumentException e) {
                throw bad(e.getMessage());
            } catch (IOException | RuntimeException e) {
                throw bad("문서 텍스트를 읽지 못했습니다: " + e.getMessage());
            }
        } else {
            text = SysValues.text(body, "text", DocText.MAX_CHARS, "본문");
            if (text == null) {
                throw bad("파일이나 본문(text)이 필요합니다");
            }
        }
        if (title == null) {
            title = fileName != null ? fileName : kind;
        }
        String ai = SysValues.yn(body, "aiUseYn", "REFERENCE".equals(kind) ? "N" : "Y");
        long id = insert(code, kind, title, fileName, text, ai, u);
        if (file != null) {
            store(code, id, fileName, file);
        }
        return get(code, id);
    }

    /** Title / AI use / text (typed documents) change. */
    @Transactional
    public Map<String, Object> update(String code, long docId, Map<String, Object> body, String user) {
        String u = SysValues.requireUser(user);
        Map<String, Object> cur = row(code, docId);
        String title = SysValues.text(body, "title", 300, "제목");
        String ai = SysValues.yn(body, "aiUseYn", str(cur, "AI_USE_YN"));
        String text = body.containsKey("text") && str(cur, "FILE_NAME") == null ? SysValues.text(body, "text", DocText.MAX_CHARS, "본문") : null;
        // CONTENT_TEXT is a CLOB: NVL over it would convert to VARCHAR2 (ORA-22835), so it is set only when given
        jdbc.update("UPDATE TB_SYS_DOC SET TITLE = NVL(:t, TITLE), AI_USE_YN = :a, " + (text == null ? "" : "CONTENT_TEXT = :x, ")
                        + "MOD_ID = :u, MOD_DT = SYSTIMESTAMP WHERE DOC_ID = :id",
                new MapSqlParameterSource("t", title).addValue("a", ai).addValue("x", text).addValue("u", u).addValue("id", docId));
        return get(code, docId);
    }

    @Transactional
    public Map<String, Object> delete(String code, long docId, String user) {
        SysValues.requireUser(user);
        Map<String, Object> cur = row(code, docId);
        jdbc.update("DELETE FROM TB_SYS_DOC WHERE DOC_ID = :id", new MapSqlParameterSource("id", docId));
        String path = str(cur, "STORE_PATH");
        if (path != null) {
            try {
                Files.deleteIfExists(Path.of(path));
            } catch (IOException ignored) {
                // the row is gone; a file left behind is harmless
            }
        }
        return Map.of("docId", docId, "result", "DELETED");
    }

    // ------------------------------------------------------------ gold set

    /**
     * Gold list from a CSV file (ITEM_KIND, ITEM_KEY, ITEM_NAME, PARENT_KEY) or, with body {fromDocId}, read out of a
     * reference document's text (screen analysis document format). Creates a GOLD_SET document with its items.
     */
    @Transactional
    public Map<String, Object> goldSet(String code, Map<String, Object> body, byte[] file, String fileName, String user) {
        String u = SysValues.requireUser(user);
        requireSystem(code);
        GoldItems.Parsed parsed;
        String title = SysValues.text(body, "title", 300, "제목");
        Long from = SysValues.id(body, "fromDocId");
        if (file != null) {
            try {
                parsed = GoldItems.fromCsv(DocText.decode(file));
            } catch (IllegalArgumentException e) {
                throw bad(e.getMessage());
            }
            title = title != null ? title : "정답 목록 " + fileName;
        } else if (from != null) {
            Map<String, Object> src = row(code, from);
            String text = SysValues.text(src.get("CONTENT_TEXT"));
            if (text == null || text.isBlank()) {
                throw bad("문서 #" + from + "에 추출된 텍스트가 없습니다");
            }
            parsed = GoldItems.fromScreenDoc(text);
            title = title != null ? title : "정답 목록 (" + str(src, "TITLE") + ")";
        } else {
            throw bad("CSV 파일이나 fromDocId가 필요합니다");
        }
        if (parsed.items().isEmpty()) {
            throw bad("정답 항목을 찾지 못했습니다: " + String.join(" / ", parsed.problems().subList(0, Math.min(5, parsed.problems().size()))));
        }
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("fromDocId", from);
        meta.put("stated", parsed.stated());
        meta.put("problems", parsed.problems().subList(0, Math.min(50, parsed.problems().size())));
        long id = insert(code, "GOLD_SET", title, fileName, JsonUtil.toJson(meta), "N", u);
        if (file != null) {
            store(code, id, fileName, file);
        }
        List<SqlParameterSource> batch = new ArrayList<>();
        int no = 0;
        for (GoldItems.Item it : parsed.items()) {
            batch.add(new MapSqlParameterSource("c", code).addValue("d", id).addValue("n", ++no).addValue("k", it.kind()).addValue("key", it.key())
                    .addValue("name", it.name()).addValue("p", it.parent()).addValue("a", it.attr().isEmpty() ? null : JsonUtil.toJson(it.attr())));
        }
        jdbc.batchUpdate("INSERT INTO TB_SYS_GOLD_ITEM (SYSTEM_CODE, DOC_ID, ITEM_NO, ITEM_KIND, ITEM_KEY, ITEM_NAME, PARENT_KEY, ATTR_JSON) "
                + "VALUES (:c, :d, :n, :k, :key, :name, :p, JSON(:a))", batch.toArray(SqlParameterSource[]::new));
        Map<String, Object> out = get(code, id);
        out.put("problems", meta.get("problems"));
        return out;
    }

    /** Latest gold list of the system (docId of the GOLD_SET document) or null. */
    public Long latestGold(String code) {
        List<Long> l = jdbc.queryForList("SELECT MAX(DOC_ID) FROM TB_SYS_DOC WHERE SYSTEM_CODE = :c AND DOC_KIND = 'GOLD_SET'",
                new MapSqlParameterSource("c", code), Long.class);
        return l.isEmpty() ? null : l.get(0);
    }

    /**
     * Gold list vs a RUN (system_info_manager 6.8): MENU vs the menus with an entry URL, SCREEN vs the screens' folder
     * + file, URL vs menu URLs and backend entry URLs, API vs REST "METHOD URL". runId null = the baseline RUNs.
     */
    public Map<String, Object> compare(String code, Long runId, Long docId) {
        Map<String, Object> sys = requireSystem(code);
        Long gold = docId != null ? docId : latestGold(code);
        if (gold == null) {
            throw notFound("등록된 정답 목록이 없습니다");
        }
        Map<String, Object> goldDoc = row(code, gold);
        if (!"GOLD_SET".equals(str(goldDoc, "DOC_KIND"))) {
            throw bad("문서 #" + gold + "은(는) 정답 목록이 아닙니다");
        }
        Long fe = num(sys, "BASE_FE_RUN_ID");
        Long be = num(sys, "BASE_BE_RUN_ID");
        if (runId != null) {
            Map<String, Object> r = jdbc.queryForList("SELECT PROJECT_CODE, SOURCE_KIND, LINKED_RUN_ID FROM TB_ANALYSIS_RUN WHERE RUN_ID = :id",
                    new MapSqlParameterSource("id", runId)).stream().findFirst().orElseThrow(() -> notFound("RUN #" + runId + "을(를) 찾을 수 없습니다"));
            if (!code.equals(str(r, "PROJECT_CODE"))) {
                throw bad("RUN #" + runId + "은(는) 다른 시스템의 RUN입니다");
            }
            String kind = str(r, "SOURCE_KIND");
            if ("FRONTEND".equals(kind)) {
                fe = runId;
                be = num(r, "LINKED_RUN_ID");
            } else if ("FULL".equals(kind)) {
                fe = runId;
                be = runId;
            } else {
                be = runId;
                fe = null;
            }
        }
        Map<String, List<String>> goldKeys = new LinkedHashMap<>();
        for (Map<String, Object> g : jdbc.queryForList("SELECT ITEM_KIND, ITEM_KEY FROM TB_SYS_GOLD_ITEM WHERE DOC_ID = :d ORDER BY ITEM_NO",
                new MapSqlParameterSource("d", gold))) {
            goldKeys.computeIfAbsent(str(g, "ITEM_KIND"), k -> new ArrayList<>()).add(str(g, "ITEM_KEY"));
        }
        Map<String, Object> kinds = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> e : goldKeys.entrySet()) {
            Set<String> actual = actual(e.getKey(), fe, be);
            Map<String, Object> k = new LinkedHashMap<>();
            k.put("source", "MENU".equals(e.getKey()) || "SCREEN".equals(e.getKey()) || "URL".equals(e.getKey()) && fe != null
                    ? runLabel(fe, "화면") : runLabel(be, "백엔드"));
            if (actual == null) {
                k.put("gold", e.getValue().size());
                k.put("message", "비교할 RUN이 없습니다");
                kinds.put(e.getKey(), k);
                continue;
            }
            GoldSetComparator.KeyDiff d = GoldSetComparator.compareKeys(e.getValue(), actual);
            if ("URL".equals(e.getKey()) && fe != null && be != null) {
                Set<String> beUrls = backendUrls(be);
                k.put("inBackend", GoldSetComparator.compareKeys(e.getValue(), beUrls).score().matched());
            }
            GoldSetComparator.Score s = d.score();
            k.put("gold", new LinkedHashSet<>(e.getValue()).size());
            k.put("actual", actual.size());
            k.put("matched", s.matched());
            k.put("missing", s.missing());
            k.put("extra", s.extra());
            k.put("recall", Math.round(s.recall() * 1000) / 10.0);
            k.put("precision", Math.round(s.precision() * 1000) / 10.0);
            k.put("missingSamples", d.missing().stream().limit(SAMPLE).toList());
            k.put("extraSamples", d.extra().stream().limit(SAMPLE).toList());
            kinds.put(e.getKey(), k);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("docId", gold);
        out.put("title", str(goldDoc, "TITLE"));
        Map<String, Object> meta = meta(goldDoc);
        out.put("stated", meta.get("stated"));
        out.put("feRunId", fe);
        out.put("beRunId", be);
        if (fe != null) {
            out.put("screenGroups", jdbc.queryForList("SELECT GROUP_KIND, COUNT(*) AS N FROM TB_FE_SCREEN_GROUP WHERE RUN_ID = :r GROUP BY GROUP_KIND",
                    new MapSqlParameterSource("r", fe)).stream().collect(java.util.stream.Collectors.toMap(r -> str(r, "GROUP_KIND"), r -> num(r, "N"),
                    (a, b) -> a, LinkedHashMap::new)));
        }
        out.put("kinds", kinds);
        return out;
    }

    /** Short line per kind for the readiness check, or null without gold list / RUN. */
    @SuppressWarnings("unchecked")
    public String compareSummary(String code) {
        if (latestGold(code) == null) {
            return null;
        }
        Map<String, Object> c = compare(code, null, null);
        List<String> parts = new ArrayList<>();
        ((Map<String, Object>) c.get("kinds")).forEach((kind, v) -> {
            Map<String, Object> m = (Map<String, Object>) v;
            if (m.get("actual") != null) {
                parts.add(kind + " 정답 " + m.get("gold") + " / 결과 " + m.get("actual") + " (일치 " + m.get("matched") + ", 누락 " + m.get("missing")
                        + ", 초과 " + m.get("extra") + ")");
            }
        });
        return parts.isEmpty() ? null : String.join(" · ", parts);
    }

    /** Backend entry URLs; one method may map several (URL_PATH "/a/list.do,/a/search.do"). */
    private Set<String> backendUrls(Long be) {
        if (be == null) {
            return null;
        }
        Set<String> out = new LinkedHashSet<>();
        for (String u : jdbc.queryForList("SELECT DISTINCT URL_PATH FROM TB_SRC_METHOD WHERE RUN_ID = :be AND URL_PATH IS NOT NULL",
                new MapSqlParameterSource("be", be), String.class)) {
            for (String part : u.split(",")) {
                if (!part.isBlank()) {
                    out.add(part.strip());
                }
            }
        }
        return out;
    }

    private Set<String> actual(String kind, Long fe, Long be) {
        MapSqlParameterSource p = new MapSqlParameterSource("fe", fe).addValue("be", be);
        return switch (kind) {
            case "MENU" -> fe == null ? null : new LinkedHashSet<>(jdbc.queryForList(
                    "SELECT MENU_ID FROM TB_FE_MENU WHERE RUN_ID = :fe AND ENTRY_URL IS NOT NULL", p, String.class));
            case "SCREEN" -> fe == null ? null : new LinkedHashSet<>(jdbc.queryForList(
                    "SELECT NVL(FOLDER_PATH, '') || REGEXP_REPLACE(FILE_NAME, '\\.(jsp|jsx|tsx|vue)$', '') FROM TB_FE_SCREEN WHERE RUN_ID = :fe", p,
                    String.class));
            // gold URLs are menu entry URLs: compared with the screen RUN's menu URLs (the backend's own URLs are far more)
            case "URL" -> fe != null ? new LinkedHashSet<>(jdbc.queryForList("SELECT DISTINCT ENTRY_URL FROM TB_FE_MENU WHERE RUN_ID = :fe "
                    + "AND ENTRY_URL IS NOT NULL", p, String.class)) : backendUrls(be);
            case "API" -> be == null ? null : new LinkedHashSet<>(jdbc.queryForList("SELECT DISTINCT CASE WHEN HTTP_METHOD IS NULL THEN URL_PATH "
                    + "ELSE HTTP_METHOD || ' ' || URL_PATH END FROM TB_SRC_METHOD WHERE RUN_ID = :be AND ENTRY_TYPE = 'REST' AND URL_PATH IS NOT NULL",
                    p, String.class));
            default -> null;
        };
    }

    // ------------------------------------------------------------ AI context

    /**
     * System context for prompts: business description and glossary documents marked for AI use, capped at
     * AI_CONTEXT_MAX characters. Empty when there are none (the prompt is then unchanged).
     */
    /** aiContext of the system a RUN belongs to. */
    public String aiContextForRun(long runId) {
        List<String> c = jdbc.queryForList("SELECT PROJECT_CODE FROM TB_ANALYSIS_RUN WHERE RUN_ID = :r", new MapSqlParameterSource("r", runId), String.class);
        return c.isEmpty() ? "" : aiContext(c.get(0));
    }

    public String aiContext(String code) {
        if (code == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (Map<String, Object> r : jdbc.queryForList("SELECT DOC_KIND, TITLE, CONTENT_TEXT FROM TB_SYS_DOC WHERE SYSTEM_CODE = :c "
                + "AND AI_USE_YN = 'Y' AND DOC_KIND IN ('BIZ_DESC', 'GLOSSARY') ORDER BY DECODE(DOC_KIND, 'BIZ_DESC', 1, 2), DOC_ID",
                new MapSqlParameterSource("c", code))) {
            String text = SysValues.text(r.get("CONTENT_TEXT"));
            if (text == null || text.isBlank()) {
                continue;
            }
            sb.append("[").append("BIZ_DESC".equals(str(r, "DOC_KIND")) ? "시스템 설명" : "용어집").append(": ").append(str(r, "TITLE")).append("]\n")
                    .append(text.strip()).append("\n\n");
            if (sb.length() >= AI_CONTEXT_MAX) {
                break;
            }
        }
        String s = sb.toString().strip();
        return s.length() > AI_CONTEXT_MAX ? s.substring(0, AI_CONTEXT_MAX) + "…" : s;
    }

    // ------------------------------------------------------------ helpers

    private long insert(String code, String kind, String title, String fileName, String text, String ai, String u) {
        var keys = new org.springframework.jdbc.support.GeneratedKeyHolder();
        jdbc.update("INSERT INTO TB_SYS_DOC (SYSTEM_CODE, DOC_KIND, TITLE, FILE_NAME, CONTENT_TEXT, AI_USE_YN, REG_ID) "
                        + "VALUES (:c, :k, :t, :f, :x, :a, :u)",
                new MapSqlParameterSource("c", code).addValue("k", kind).addValue("t", cut(title, 300)).addValue("f", cut(fileName, 300))
                        .addValue("x", text).addValue("a", ai).addValue("u", u), keys, new String[] {"DOC_ID"});
        return keys.getKey().longValue();
    }

    private void store(String code, long id, String fileName, byte[] file) {
        String safe = (fileName == null ? "file" : Path.of(fileName).getFileName().toString()).replaceAll("[^\\w.가-힣-]", "_");
        Path dir = Path.of(props.getWorkspaceDir(), "docs", code);
        Path p = dir.resolve(id + "-" + safe);
        try {
            Files.createDirectories(dir);
            Files.write(p, file);
        } catch (IOException e) {
            throw bad("파일을 저장하지 못했습니다: " + e.getMessage());
        }
        jdbc.update("UPDATE TB_SYS_DOC SET STORE_PATH = :p WHERE DOC_ID = :id", new MapSqlParameterSource("p", p.toString()).addValue("id", id));
    }

    private Map<String, Long> itemCounts(long docId) {
        Map<String, Long> m = new LinkedHashMap<>();
        jdbc.queryForList("SELECT ITEM_KIND, COUNT(*) AS N FROM TB_SYS_GOLD_ITEM WHERE DOC_ID = :d GROUP BY ITEM_KIND ORDER BY ITEM_KIND",
                new MapSqlParameterSource("d", docId)).forEach(r -> m.put(str(r, "ITEM_KIND"), num(r, "N")));
        return m;
    }

    private Map<String, Object> requireSystem(String code) {
        List<Map<String, Object>> r = jdbc.queryForList("SELECT * FROM TB_SYS_SYSTEM WHERE SYSTEM_CODE = :c", new MapSqlParameterSource("c", code));
        if (r.isEmpty()) {
            throw notFound("시스템 " + code + "을(를) 찾을 수 없습니다");
        }
        return r.get(0);
    }

    private Map<String, Object> row(String code, long docId) {
        List<Map<String, Object>> r = jdbc.queryForList("SELECT * FROM TB_SYS_DOC WHERE DOC_ID = :id AND SYSTEM_CODE = :c",
                new MapSqlParameterSource("id", docId).addValue("c", code));
        if (r.isEmpty()) {
            throw notFound("문서 #" + docId + "을(를) 찾을 수 없습니다");
        }
        return r.get(0);
    }

    private static Map<String, Object> meta(Map<String, Object> goldDoc) {
        try {
            Map<String, Object> m = JsonUtil.toMap(SysValues.text(goldDoc.get("CONTENT_TEXT")));
            return m == null ? Map.of() : m;
        } catch (RuntimeException e) {
            return Map.of();
        }
    }

    private static Map<String, Object> view(Map<String, Object> r, boolean withText) {
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("docId", num(r, "DOC_ID"));
        v.put("docKind", str(r, "DOC_KIND"));
        v.put("title", str(r, "TITLE"));
        v.put("fileName", str(r, "FILE_NAME"));
        v.put("aiUseYn", str(r, "AI_USE_YN"));
        v.put("regId", str(r, "REG_ID"));
        v.put("regDt", r.get("REG_DT"));
        v.put("modId", str(r, "MOD_ID"));
        v.put("modDt", r.get("MOD_DT"));
        if (r.containsKey("TEXT_LEN")) {
            v.put("textLength", num(r, "TEXT_LEN"));
        }
        if (r.containsKey("ITEMS")) {
            v.put("items", num(r, "ITEMS"));
        }
        if (withText) {
            String text = SysValues.text(r.get("CONTENT_TEXT"));
            if ("GOLD_SET".equals(str(r, "DOC_KIND"))) {
                v.put("meta", meta(r));
            } else {
                v.put("textLength", text == null ? 0 : text.length());
                v.put("text", text == null ? null : text.length() > 20_000 ? text.substring(0, 20_000) + "\n…(이하 생략)" : text);
            }
        }
        return v;
    }

    private static String runLabel(Long runId, String label) {
        return runId == null ? label + " RUN 없음" : label + " RUN #" + runId;
    }

    private static String cut(String s, int n) {
        return s == null ? null : s.length() > n ? s.substring(0, n) : s;
    }

}
