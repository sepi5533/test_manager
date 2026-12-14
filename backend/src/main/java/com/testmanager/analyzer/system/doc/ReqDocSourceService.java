package com.testmanager.analyzer.system.doc;

import static com.testmanager.analyzer.system.SysValues.bad;
import static com.testmanager.analyzer.system.SysValues.notFound;
import static com.testmanager.analyzer.system.SysValues.num;
import static com.testmanager.analyzer.system.SysValues.str;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.testmanager.analyzer.system.SysValues;
import com.testmanager.analyzer.system.SystemSourceService;

/**
 * Requirement definition documents of a system, kept apart for the backend (program documents) and the frontend
 * (screen documents): where the list file and the documents folder are (TB_SYS_REQ_SRC), a preview of the documents
 * found, and loading them into TB_TEST_REQUIREMENT, one requirement per document, replacing that scope's rows only.
 */
@Service
public class ReqDocSourceService {

    public static final List<String> SCOPES = List.of(ReqDocParser.BACKEND, ReqDocParser.FRONTEND);
    static final int MAX_DOCS = 5000;
    static final long MAX_DOC_BYTES = 5L * 1024 * 1024;
    private static final long MAX_LIST_BYTES = 30L * 1024 * 1024;

    private final NamedParameterJdbcTemplate jdbc;
    private final SystemSourceService sources;

    public ReqDocSourceService(DataSource dataSource, SystemSourceService sources) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.sources = sources;
    }

    /** Both scopes (a scope not saved yet comes with the default pattern) and the loaded requirement counts. */
    public Map<String, Object> get(String code) {
        requireSystem(code);
        Map<String, Map<String, Object>> saved = new LinkedHashMap<>();
        jdbc.queryForList("SELECT * FROM TB_SYS_REQ_SRC WHERE SYSTEM_CODE = :c", new MapSqlParameterSource("c", code))
                .forEach(r -> saved.put(str(r, "REQ_SCOPE"), r));
        Map<String, Long> loaded = new LinkedHashMap<>();
        jdbc.queryForList("SELECT NVL(REQ_SCOPE, 'CSV') AS S, COUNT(*) AS N FROM TB_TEST_REQUIREMENT WHERE PROJECT_CODE = :c GROUP BY REQ_SCOPE",
                new MapSqlParameterSource("c", code)).forEach(r -> loaded.put(str(r, "S"), num(r, "N")));
        List<Map<String, Object>> list = new ArrayList<>();
        for (String s : SCOPES) {
            list.add(view(s, saved.get(s), loaded.getOrDefault(s, 0L)));
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("scopes", list);
        out.put("csvRequirements", loaded.getOrDefault("CSV", 0L));
        return out;
    }

    /** Saves a scope: body {listFilePath?, folderPath?, filePattern?, useYn?}. */
    @Transactional
    public Map<String, Object> save(String code, String scope, Map<String, Object> body, String user) {
        String u = SysValues.requireUser(user);
        requireSystem(code);
        String s = scope(scope);
        String list = SysValues.text(body, "listFilePath", 1000, "정의서 목록 파일");
        String folder = SysValues.text(body, "folderPath", 1000, "정의서 폴더");
        String pattern = SysValues.text(body, "filePattern", 500, "파일 패턴");
        String use = SysValues.yn(body, "useYn", "Y");
        if (list != null) {
            Path p = sources.checkLocalPath(list);
            if (!Files.isRegularFile(p)) {
                throw bad("정의서 목록 파일이 없습니다: " + list);
            }
            list = p.toString();
        }
        if (folder != null) {
            Path p = sources.checkLocalPath(folder);
            if (!Files.isDirectory(p)) {
                throw bad("정의서 폴더가 없습니다: " + folder);
            }
            folder = p.toString();
        }
        MapSqlParameterSource p = new MapSqlParameterSource("c", code).addValue("s", s).addValue("l", list).addValue("f", folder)
                .addValue("pt", pattern).addValue("y", use).addValue("u", u);
        int n = jdbc.update("UPDATE TB_SYS_REQ_SRC SET LIST_FILE_PATH = :l, FOLDER_PATH = :f, FILE_PATTERN = :pt, USE_YN = :y, MOD_ID = :u, "
                + "MOD_DT = SYSTIMESTAMP WHERE SYSTEM_CODE = :c AND REQ_SCOPE = :s", p);
        if (n == 0) {
            jdbc.update("INSERT INTO TB_SYS_REQ_SRC (SYSTEM_CODE, REQ_SCOPE, LIST_FILE_PATH, FOLDER_PATH, FILE_PATTERN, USE_YN, REG_ID) "
                    + "VALUES (:c, :s, :l, :f, :pt, :y, :u)", p);
        }
        return get(code);
    }

    /** Documents found in the scope's folder, read but not stored: per document reqId, name, menus, URLs and detail counts. */
    public Map<String, Object> scan(String code, String scope) {
        Map<String, Object> src = saved(code, scope(scope));
        Scan sc = read(src);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("scope", str(src, "REQ_SCOPE"));
        out.put("folderPath", str(src, "FOLDER_PATH"));
        out.put("filePattern", pattern(src));
        out.put("docCount", sc.docs.size());
        out.put("detailCount", sc.docs.stream().mapToInt(ReqDocParser.Doc::detailCount).sum());
        Map<String, Long> chapters = new LinkedHashMap<>();
        sc.docs.forEach(d -> chapters.merge(d.bizArea() == null ? "(폴더 최상위)" : d.bizArea(), 1L, Long::sum));
        out.put("chapters", chapters);
        out.put("docs", sc.docs.stream().map(ReqDocSourceService::docView).toList());
        out.put("skipped", sc.skipped);
        out.put("problems", sc.problems);
        return out;
    }

    /**
     * Replaces the scope's requirements (REQ_SCOPE = scope) with one row per document. Requirement IDs already used by
     * another scope or by the CSV list are skipped and reported.
     */
    @Transactional
    public Map<String, Object> load(String code, String scope, String user) {
        String u = SysValues.requireUser(user);
        String s = scope(scope);
        Map<String, Object> src = saved(code, s);
        if (!"Y".equals(str(src, "USE_YN"))) {
            throw bad(label(s) + " 요구사항 정의서는 사용 안 함으로 되어 있습니다");
        }
        Scan sc = read(src);
        if (sc.docs.isEmpty()) {
            throw bad("정의서 폴더에서 패턴(" + pattern(src) + ")에 맞는 문서를 찾지 못했습니다");
        }
        MapSqlParameterSource cs = new MapSqlParameterSource("p", code).addValue("s", s);
        int removed = jdbc.update("DELETE FROM TB_TEST_REQUIREMENT WHERE PROJECT_CODE = :p AND REQ_SCOPE = :s", cs);
        Set<String> taken = new LinkedHashSet<>(jdbc.queryForList("SELECT REQ_ID FROM TB_TEST_REQUIREMENT WHERE PROJECT_CODE = :p", cs, String.class));
        List<SqlParameterSource> batch = new ArrayList<>();
        List<String> conflicts = new ArrayList<>();
        int items = 0;
        for (ReqDocParser.Doc d : sc.docs) {
            if (!taken.add(d.reqId())) {
                conflicts.add(d.reqId() + " (" + d.relPath() + ")");
                continue;
            }
            items += d.detailCount();
            batch.add(new MapSqlParameterSource("p", code).addValue("id", d.reqId()).addValue("nm", d.name()).addValue("area", d.bizArea())
                    .addValue("ds", d.desc()).addValue("pr", d.priority()).addValue("mp", d.matchPattern())
                    .addValue("src", cut(d.relPath(), 500)).addValue("u", u).addValue("s", s).addValue("dc", d.detailCount()));
        }
        jdbc.batchUpdate("INSERT INTO TB_TEST_REQUIREMENT (PROJECT_CODE, REQ_ID, REQ_NAME, BIZ_AREA, REQ_DESC, PRIORITY, MATCH_PATTERN, SOURCE_REF, "
                + "REG_ID, REQ_SCOPE, DETAIL_CNT) VALUES (:p, :id, :nm, :area, :ds, :pr, :mp, :src, :u, :s, :dc)", batch.toArray(SqlParameterSource[]::new));
        jdbc.update("UPDATE TB_SYS_REQ_SRC SET LAST_LOADED_AT = SYSTIMESTAMP, LAST_LOADED_BY = :u, LAST_LOADED_DOCS = :d, LAST_LOADED_ITEMS = :i "
                        + "WHERE SYSTEM_CODE = :c AND REQ_SCOPE = :s",
                new MapSqlParameterSource("u", u).addValue("d", batch.size()).addValue("i", items).addValue("c", code).addValue("s", s));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("scope", s);
        out.put("loaded", batch.size());
        out.put("removed", removed);
        out.put("detailCount", items);
        out.put("conflicts", conflicts.subList(0, Math.min(50, conflicts.size())));
        out.put("problems", sc.problems);
        out.put("note", "다음 TC 생성(재생성)부터 메뉴 ID·URL" + (ReqDocParser.BACKEND.equals(s) ? "·컨트롤러" : "") + "로 시나리오 요구사항 ID가 자동 연결됩니다");
        return out;
    }

    /** Removes the scope's loaded requirements. */
    @Transactional
    public Map<String, Object> unload(String code, String scope, String user) {
        String u = SysValues.requireUser(user);
        String s = scope(scope);
        requireSystem(code);
        int n = jdbc.update("DELETE FROM TB_TEST_REQUIREMENT WHERE PROJECT_CODE = :p AND REQ_SCOPE = :s", new MapSqlParameterSource("p", code).addValue("s", s));
        jdbc.update("UPDATE TB_SYS_REQ_SRC SET LAST_LOADED_AT = NULL, LAST_LOADED_BY = NULL, LAST_LOADED_DOCS = NULL, LAST_LOADED_ITEMS = NULL, "
                + "MOD_ID = :u, MOD_DT = SYSTIMESTAMP WHERE SYSTEM_CODE = :c AND REQ_SCOPE = :s", new MapSqlParameterSource("u", u).addValue("c", code).addValue("s", s));
        return Map.of("scope", s, "removed", n);
    }

    /** Text of the list file (rel null) or of one document below the folder (rel = path from the scan). */
    public Map<String, Object> text(String code, String scope, String rel) {
        Map<String, Object> src = saved(code, scope(scope));
        Path file;
        if (rel == null || rel.isBlank()) {
            String l = str(src, "LIST_FILE_PATH");
            if (l == null) {
                throw notFound("정의서 목록 파일이 지정되지 않았습니다");
            }
            file = sources.checkLocalPath(l);
        } else {
            Path root = folder(src);
            file = root.resolve(rel.replace('\\', '/')).normalize();
            if (!file.startsWith(root)) {
                throw bad("정의서 폴더 밖의 파일입니다: " + rel);
            }
        }
        if (!Files.isRegularFile(file)) {
            throw notFound("파일이 없습니다: " + file);
        }
        String text;
        try {
            if (Files.size(file) > MAX_LIST_BYTES) {
                throw bad("파일이 30MB를 넘습니다");
            }
            text = DocText.extract(Files.readAllBytes(file), file.getFileName().toString());
        } catch (IllegalArgumentException e) {
            throw bad(e.getMessage());
        } catch (IOException e) {
            throw bad("파일을 읽지 못했습니다: " + e.getMessage());
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("path", file.toString());
        out.put("textLength", text == null ? 0 : text.length());
        out.put("text", text == null ? "" : text.length() > 200_000 ? text.substring(0, 200_000) + "\n…(이하 생략)" : text);
        return out;
    }

    // ------------------------------------------------------------ helpers

    private record Scan(List<ReqDocParser.Doc> docs, List<String> skipped, List<String> problems) {
    }

    private Scan read(Map<String, Object> src) {
        Path root = folder(src);
        String pattern = pattern(src);
        List<Path> files;
        try (Stream<Path> w = Files.walk(root)) {
            files = w.filter(Files::isRegularFile).sorted(Comparator.comparing(p -> root.relativize(p).toString())).toList();
        } catch (IOException e) {
            throw bad("정의서 폴더를 읽지 못했습니다: " + e.getMessage());
        }
        List<ReqDocParser.Doc> docs = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        for (Path f : files) {
            String rel = root.relativize(f).toString().replace('\\', '/');
            if (!ReqDocParser.matches(f.getFileName().toString(), pattern)) {
                if (skipped.size() < 50) {
                    skipped.add(rel);
                }
                continue;
            }
            if (docs.size() >= MAX_DOCS) {
                problems.add("문서가 " + MAX_DOCS + "개를 넘어 나머지는 읽지 않았습니다");
                break;
            }
            try {
                if (Files.size(f) > MAX_DOC_BYTES) {
                    problems.add(rel + ": 5MB 초과");
                    continue;
                }
                ReqDocParser.Doc d = ReqDocParser.parse(str(src, "REQ_SCOPE"), rel, DocText.decode(Files.readAllBytes(f)));
                if (d.matchPattern() == null && problems.size() < 100) {
                    problems.add(rel + ": 메뉴 ID·URL·JSP가 없어 시나리오에 자동 연결되지 않습니다 (추적표에는 포함)");
                }
                docs.add(d);
            } catch (IOException | RuntimeException e) {
                problems.add(rel + ": " + e.getMessage());
            }
        }
        Map<String, String> firstPath = new LinkedHashMap<>();
        for (ReqDocParser.Doc d : docs) {
            String prev = firstPath.putIfAbsent(d.reqId(), d.relPath());
            if (prev != null && problems.size() < 100) {
                problems.add("요구사항 ID " + d.reqId() + " 중복: " + prev + " / " + d.relPath() + " (앞 문서만 적재)");
            }
        }
        return new Scan(docs, skipped, problems);
    }

    private Path folder(Map<String, Object> src) {
        String f = str(src, "FOLDER_PATH");
        if (f == null) {
            throw bad(label(str(src, "REQ_SCOPE")) + " 정의서 폴더가 지정되지 않았습니다");
        }
        Path p = sources.checkLocalPath(f);
        if (!Files.isDirectory(p)) {
            throw bad("정의서 폴더가 없습니다: " + f);
        }
        return p;
    }

    private static String pattern(Map<String, Object> src) {
        String p = str(src, "FILE_PATTERN");
        return p == null || p.isBlank() ? ReqDocParser.defaultPattern(str(src, "REQ_SCOPE")) : p;
    }

    private Map<String, Object> saved(String code, String scope) {
        requireSystem(code);
        List<Map<String, Object>> r = jdbc.queryForList("SELECT * FROM TB_SYS_REQ_SRC WHERE SYSTEM_CODE = :c AND REQ_SCOPE = :s",
                new MapSqlParameterSource("c", code).addValue("s", scope));
        if (r.isEmpty()) {
            throw notFound(label(scope) + " 요구사항 정의서 위치가 저장되지 않았습니다");
        }
        return r.get(0);
    }

    private void requireSystem(String code) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM TB_SYS_SYSTEM WHERE SYSTEM_CODE = :c", new MapSqlParameterSource("c", code), Integer.class);
        if (n == null || n == 0) {
            throw notFound("시스템 " + code + "을(를) 찾을 수 없습니다");
        }
    }

    private static String scope(String s) {
        String v = s == null ? "" : s.strip().toUpperCase(java.util.Locale.ROOT);
        if (!SCOPES.contains(v)) {
            throw bad("구분은 BACKEND / FRONTEND 입니다: " + s);
        }
        return v;
    }

    static String label(String scope) {
        return ReqDocParser.BACKEND.equals(scope) ? "백엔드" : "프론트엔드(화면)";
    }

    private static Map<String, Object> view(String scope, Map<String, Object> r, long loaded) {
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("scope", scope);
        v.put("saved", r != null);
        v.put("listFilePath", r == null ? null : str(r, "LIST_FILE_PATH"));
        v.put("folderPath", r == null ? null : str(r, "FOLDER_PATH"));
        v.put("filePattern", r == null || str(r, "FILE_PATTERN") == null ? ReqDocParser.defaultPattern(scope) : str(r, "FILE_PATTERN"));
        v.put("useYn", r == null ? "Y" : str(r, "USE_YN"));
        v.put("lastLoadedAt", r == null ? null : r.get("LAST_LOADED_AT"));
        v.put("lastLoadedBy", r == null ? null : str(r, "LAST_LOADED_BY"));
        v.put("lastLoadedDocs", r == null ? null : num(r, "LAST_LOADED_DOCS"));
        v.put("lastLoadedItems", r == null ? null : num(r, "LAST_LOADED_ITEMS"));
        v.put("loadedRequirements", loaded);
        return v;
    }

    private static Map<String, Object> docView(ReqDocParser.Doc d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("reqId", d.reqId());
        m.put("name", d.name());
        m.put("bizArea", d.bizArea());
        m.put("relPath", d.relPath());
        m.put("menuIds", d.menuIds());
        m.put("urls", d.urls());
        m.put("jsps", d.jsps());
        m.put("detailCount", d.detailCount());
        m.put("detailByType", d.detailByType());
        m.put("priority", d.priority());
        return m;
    }

    private static String cut(String s, int n) {
        return s == null ? null : s.length() > n ? s.substring(0, n) : s;
    }
}
