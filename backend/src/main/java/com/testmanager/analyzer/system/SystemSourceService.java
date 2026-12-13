package com.testmanager.analyzer.system;

import static com.testmanager.analyzer.system.SysValues.bad;
import static com.testmanager.analyzer.system.SysValues.notFound;
import static com.testmanager.analyzer.system.SysValues.num;
import static com.testmanager.analyzer.system.SysValues.str;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.config.AnalyzerProperties;

/**
 * Source units of a system (system_info_manager 4.2 TB_SYS_SOURCE). A RUN is started from one source unit: the
 * server fills its VCS, path, branch, exclude folders, charset and Java level (resolve) so the person only picks it.
 */
@Service
public class SystemSourceService {

    static final List<String> ROLES = List.of("BACKEND", "FRONTEND", "FULL", "COMMON", "SQL", "DOC");
    static final List<String> VCS_TYPES = List.of("LOCAL", "GIT", "SVN");
    /** Roles an analysis RUN can be started from, and the RUN kind each starts. */
    static final Map<String, String> RUN_KIND = Map.of("BACKEND", "BACKEND", "COMMON", "BACKEND", "FRONTEND", "FRONTEND", "FULL", "FULL");
    private static final int INSPECT_MAX_FILES = 300_000;

    private final NamedParameterJdbcTemplate jdbc;
    private final AnalyzerProperties props;

    public SystemSourceService(DataSource dataSource, AnalyzerProperties props) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.props = props;
    }

    /** What a RUN takes from a source unit and its system (RunCreateRequest.sourceId). */
    public record SourceUnit(long sourceId, String systemCode, String sourceName, String role, String vcsType, String repoUrl,
                             String branch, String localPath, List<String> excludeDirs, List<String> libDirs, boolean includeTest,
                             String charset, String languageLevel, Long baseBeRunId, boolean active, boolean systemActive) {

        /** RUN kind (BACKEND / FRONTEND / FULL) or null when the role is not analyzable (SQL, DOC). */
        public String runKind() {
            return RUN_KIND.get(role);
        }
    }

    // ------------------------------------------------------------ read

    public List<Map<String, Object>> list(String code, boolean includeUnused) {
        requireSystem(code);
        List<Map<String, Object>> rows = jdbc.queryForList("SELECT S.*, L.SOURCE_NAME AS LINK_NAME, "
                + "(SELECT MAX(R.RUN_ID) FROM TB_ANALYSIS_RUN R WHERE R.SOURCE_ID = S.SOURCE_ID) AS LAST_RUN_ID, "
                + "(SELECT COUNT(*) FROM TB_ANALYSIS_RUN R WHERE R.SOURCE_ID = S.SOURCE_ID) AS RUN_COUNT "
                + "FROM TB_SYS_SOURCE S LEFT JOIN TB_SYS_SOURCE L ON L.SOURCE_ID = S.LINK_SOURCE_ID "
                + "WHERE S.SYSTEM_CODE = :c" + (includeUnused ? "" : " AND S.USE_YN = 'Y'") + " ORDER BY S.SORT_NO, S.SOURCE_ID",
                new MapSqlParameterSource("c", code));
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            Map<String, Object> v = view(r);
            Long last = num(r, "LAST_RUN_ID");
            if (last != null) {
                List<Map<String, Object>> lr = jdbc.queryForList("SELECT RUN_ID, STATUS, SOURCE_KIND, FINISHED_AT, LINKED_RUN_ID "
                        + "FROM TB_ANALYSIS_RUN WHERE RUN_ID = :id", new MapSqlParameterSource("id", last));
                if (!lr.isEmpty()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("runId", last);
                    m.put("status", lr.get(0).get("STATUS"));
                    m.put("sourceKind", lr.get(0).get("SOURCE_KIND"));
                    m.put("linkedRunId", num(lr.get(0), "LINKED_RUN_ID"));
                    m.put("finishedAt", lr.get(0).get("FINISHED_AT"));
                    v.put("lastRun", m);
                }
            }
            v.put("runCount", num(r, "RUN_COUNT"));
            out.add(v);
        }
        return out;
    }

    /** Source unit + system values for a RUN; refuses unknown ids. */
    public SourceUnit resolve(long sourceId) {
        List<Map<String, Object>> r = jdbc.queryForList("SELECT S.*, Y.LANGUAGE_LEVEL, Y.SOURCE_CHARSET, Y.BASE_BE_RUN_ID, Y.USE_YN AS SYS_USE "
                + "FROM TB_SYS_SOURCE S JOIN TB_SYS_SYSTEM Y ON Y.SYSTEM_CODE = S.SYSTEM_CODE WHERE S.SOURCE_ID = :id",
                new MapSqlParameterSource("id", sourceId));
        if (r.isEmpty()) {
            throw notFound("소스 단위 #" + sourceId + "을(를) 찾을 수 없습니다");
        }
        Map<String, Object> s = r.get(0);
        String charset = str(s, "CHARSET") != null ? str(s, "CHARSET") : str(s, "SOURCE_CHARSET");
        return new SourceUnit(sourceId, str(s, "SYSTEM_CODE"), str(s, "SOURCE_NAME"), str(s, "SOURCE_ROLE"), str(s, "VCS_TYPE"),
                str(s, "REPO_URL"), str(s, "BRANCH"), str(s, "LOCAL_PATH"), SysValues.list(str(s, "EXCLUDE_DIRS")),
                SysValues.list(str(s, "LIB_DIRS")), "Y".equals(str(s, "INCLUDE_TEST_YN")), charset, str(s, "LANGUAGE_LEVEL"),
                num(s, "BASE_BE_RUN_ID"), "Y".equals(str(s, "USE_YN")), "Y".equals(str(s, "SYS_USE")));
    }

    // ------------------------------------------------------------ write

    @Transactional
    public Map<String, Object> create(String code, Map<String, Object> body, String user) {
        String u = SysValues.requireUser(user);
        requireSystem(code);
        Map<String, Object> v = values(body, null);
        checkRefs(code, null, v);
        checkName(code, null, (String) v.get("sourceName"));
        MapSqlParameterSource p = params(v).addValue("code", code).addValue("user", u);
        if (v.get("sortNo") == null) {
            Integer next = jdbc.queryForObject("SELECT NVL(MAX(SORT_NO), 0) + 1 FROM TB_SYS_SOURCE WHERE SYSTEM_CODE = :code", p, Integer.class);
            p.addValue("sortNo", next);
        }
        var keys = new org.springframework.jdbc.support.GeneratedKeyHolder();
        jdbc.update("INSERT INTO TB_SYS_SOURCE (SYSTEM_CODE, SOURCE_NAME, SOURCE_ROLE, VCS_TYPE, REPO_URL, BRANCH, LOCAL_PATH, EXCLUDE_DIRS, "
                + "INCLUDE_TEST_YN, LIB_DIRS, CHARSET, LINK_SOURCE_ID, SORT_NO, USE_YN, REG_ID) VALUES (:code, :sourceName, :sourceRole, "
                + ":vcsType, :repoUrl, :branch, :localPath, :excludeDirs, :includeTestYn, :libDirs, :charset, :linkSourceId, :sortNo, "
                + ":useYn, :user)", p, keys, new String[] {"SOURCE_ID"});
        long id = keys.getKey().longValue();
        return one(code, id);
    }

    @Transactional
    public Map<String, Object> update(String code, long sourceId, Map<String, Object> body, String user) {
        String u = SysValues.requireUser(user);
        Map<String, Object> cur = view(row(code, sourceId));
        Map<String, Object> v = values(body, cur);
        checkRefs(code, sourceId, v);
        checkName(code, sourceId, (String) v.get("sourceName"));
        MapSqlParameterSource p = params(v).addValue("code", code).addValue("id", sourceId).addValue("user", u);
        if (v.get("sortNo") == null) {
            p.addValue("sortNo", cur.get("sortNo"));
        }
        jdbc.update("UPDATE TB_SYS_SOURCE SET SOURCE_NAME = :sourceName, SOURCE_ROLE = :sourceRole, VCS_TYPE = :vcsType, REPO_URL = :repoUrl, "
                + "BRANCH = :branch, LOCAL_PATH = :localPath, EXCLUDE_DIRS = :excludeDirs, INCLUDE_TEST_YN = :includeTestYn, LIB_DIRS = :libDirs, "
                + "CHARSET = :charset, LINK_SOURCE_ID = :linkSourceId, SORT_NO = :sortNo, USE_YN = :useYn, MOD_ID = :user, MOD_DT = SYSTIMESTAMP "
                + "WHERE SOURCE_ID = :id AND SYSTEM_CODE = :code", p);
        return one(code, sourceId);
    }

    /** Deletes the source unit, or only sets USE_YN=N when RUNs were started from it (design 4.4). */
    @Transactional
    public Map<String, Object> delete(String code, long sourceId, String user) {
        String u = SysValues.requireUser(user);
        row(code, sourceId);
        MapSqlParameterSource p = new MapSqlParameterSource("id", sourceId).addValue("code", code).addValue("u", u);
        Integer runs = jdbc.queryForObject("SELECT COUNT(*) FROM TB_ANALYSIS_RUN WHERE SOURCE_ID = :id", p, Integer.class);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("sourceId", sourceId);
        if (runs != null && runs > 0) {
            jdbc.update("UPDATE TB_SYS_SOURCE SET USE_YN = 'N', MOD_ID = :u, MOD_DT = SYSTIMESTAMP WHERE SOURCE_ID = :id AND SYSTEM_CODE = :code", p);
            out.put("result", "DISABLED");
            out.put("message", "RUN " + runs + "건이 이 소스 단위로 실행되어 사용 중지(USE_YN=N)로 처리했습니다");
        } else {
            jdbc.update("UPDATE TB_SYS_SOURCE SET LINK_SOURCE_ID = NULL WHERE LINK_SOURCE_ID = :id", p);
            jdbc.update("DELETE FROM TB_SYS_SOURCE WHERE SOURCE_ID = :id AND SYSTEM_CODE = :code", p);
            out.put("result", "DELETED");
        }
        return out;
    }

    /**
     * Path check of the source unit editor (design 4.5.3): counts of Java / JSP / JS files and where WEB-INF is,
     * skipping the global exclude folders plus the given extra ones. Read-only, inside allowed-local-roots only.
     */
    public Map<String, Object> inspect(String path, String extraExcludes) {
        Path root = checkLocalPath(path);
        if (!Files.isDirectory(root)) {
            throw bad("폴더가 없습니다: " + path);
        }
        Set<String> excludes = new HashSet<>();
        props.getSource().getExcludeDirs().forEach(d -> excludes.add(d.toLowerCase(Locale.ROOT)));
        SysValues.list(extraExcludes).forEach(d -> excludes.add(d.toLowerCase(Locale.ROOT)));
        int[] counts = new int[5]; // java, jsp, js, xml, all
        List<String> webInf = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        try {
            Files.walkFileTree(root, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                    if (!dir.equals(root)) {
                        String name = dir.getFileName().toString();
                        if (excludes.contains(name.toLowerCase(Locale.ROOT))) {
                            if (skipped.size() < 20) {
                                skipped.add(root.relativize(dir).toString());
                            }
                            return FileVisitResult.SKIP_SUBTREE;
                        }
                        if ("WEB-INF".equalsIgnoreCase(name) && webInf.size() < 10) {
                            webInf.add(root.relativize(dir).toString());
                        }
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    String n = file.getFileName().toString().toLowerCase(Locale.ROOT);
                    if (n.endsWith(".java")) {
                        counts[0]++;
                    } else if (n.endsWith(".jsp") || n.endsWith(".jspf")) {
                        counts[1]++;
                    } else if (n.endsWith(".js") || n.endsWith(".jsx") || n.endsWith(".ts") || n.endsWith(".tsx")) {
                        counts[2]++;
                    } else if (n.endsWith(".xml")) {
                        counts[3]++;
                    }
                    return ++counts[4] >= INSPECT_MAX_FILES ? FileVisitResult.TERMINATE : FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException exc) {
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            throw bad("폴더를 읽지 못했습니다: " + e.getMessage());
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("path", root.toString());
        out.put("javaFiles", counts[0]);
        out.put("jspFiles", counts[1]);
        out.put("jsFiles", counts[2]);
        out.put("xmlFiles", counts[3]);
        out.put("files", counts[4]);
        out.put("truncated", counts[4] >= INSPECT_MAX_FILES);
        out.put("webInf", webInf);
        out.put("excludedFolders", skipped);
        out.put("suggestedRole", counts[0] > 0 && counts[1] + counts[2] > 0 ? "FULL" : counts[0] > 0 ? "BACKEND"
                : counts[1] + counts[2] > 0 ? "FRONTEND" : null);
        return out;
    }

    // ------------------------------------------------------------ validation (no DB, unit tested)

    /** Validated column values of a create / update body; cur supplies what an update body leaves out. */
    static Map<String, Object> values(Map<String, Object> body, Map<String, Object> cur) {
        Map<String, Object> merged = new LinkedHashMap<>();
        if (cur != null) {
            merged.putAll(cur);
        }
        merged.putAll(body);
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("sourceName", SysValues.required(merged, "sourceName", 100, "소스 단위 이름"));
        String role = SysValues.oneOf(merged, "sourceRole", ROLES, "역할");
        if (role == null) {
            throw bad("역할을 고르세요 (" + String.join(" / ", ROLES) + ")");
        }
        v.put("sourceRole", role);
        String vcs = SysValues.oneOf(merged, "vcsType", VCS_TYPES, "VCS");
        vcs = vcs == null ? "LOCAL" : vcs;
        v.put("vcsType", vcs);
        String repo = SysValues.text(merged, "repoUrl", 1000, "저장소 URL");
        String path = SysValues.text(merged, "localPath", 1000, "경로");
        if ("LOCAL".equals(vcs) && path == null) {
            throw bad("LOCAL 소스 단위는 경로를 입력하세요");
        }
        if (!"LOCAL".equals(vcs) && repo == null) {
            throw bad(vcs + " 소스 단위는 저장소 URL을 입력하세요");
        }
        v.put("repoUrl", "LOCAL".equals(vcs) ? null : repo);
        v.put("branch", "LOCAL".equals(vcs) ? null : SysValues.text(merged, "branch", 200, "브랜치"));
        v.put("localPath", "LOCAL".equals(vcs) ? path : null);
        List<String> excludes = SysValues.list(merged.get("excludeDirs"));
        for (String d : excludes) {
            if (d.contains("/") || d.contains("\\") || d.equals("..") || d.equals(".")) {
                throw bad("추가 제외 폴더는 경로가 아니라 폴더 이름으로 입력하세요: " + d);
            }
        }
        String ex = SysValues.joinOrNull(excludes);
        if (ex != null && ex.length() > 2000) {
            throw bad("추가 제외 폴더가 너무 깁니다 (2000자)");
        }
        v.put("excludeDirs", ex);
        String libs = SysValues.joinOrNull(SysValues.list(merged.get("libDirs")));
        if (libs != null && libs.length() > 2000) {
            throw bad("JAR 폴더가 너무 깁니다 (2000자)");
        }
        v.put("libDirs", libs);
        v.put("includeTestYn", SysValues.yn(merged, "includeTestYn", SysValues.yn(merged, "includeTest", "N")));
        v.put("charset", charset(SysValues.text(merged, "charset", 30, "문자셋")));
        v.put("linkSourceId", SysValues.id(merged, "linkSourceId"));
        Long sort = SysValues.id(merged, "sortNo");
        if (sort != null && (sort < 0 || sort > 9999)) {
            throw bad("표시 순서는 0~9999입니다");
        }
        v.put("sortNo", sort);
        v.put("useYn", SysValues.yn(merged, "useYn", "Y"));
        return v;
    }

    /** Canonical charset name, or null; unknown names are refused. */
    static String charset(String name) {
        if (name == null) {
            return null;
        }
        try {
            String n = name.strip();
            Charset cs = Charset.forName(n);
            // keep the well-known spelling people use (MS949), the JDK alias is x-windows-949
            return n.equalsIgnoreCase("MS949") || n.equalsIgnoreCase("CP949") ? "MS949" : cs.name();
        } catch (Exception e) {
            throw bad("지원하지 않는 문자셋입니다: " + name);
        }
    }

    // ------------------------------------------------------------ helpers

    /** Normalized LOCAL path inside analyzer.source.allowed-local-roots. */
    public Path checkLocalPath(String path) {
        if (path == null || path.isBlank()) {
            throw bad("경로를 입력하세요");
        }
        Path p;
        try {
            p = Path.of(path.strip()).toAbsolutePath().normalize();
        } catch (Exception e) {
            throw bad("경로 형식이 올바르지 않습니다: " + path);
        }
        List<Path> roots = props.getSource().getAllowedLocalRoots().stream().map(r -> Path.of(r).toAbsolutePath().normalize()).toList();
        if (!roots.isEmpty() && roots.stream().noneMatch(p::startsWith)) {
            throw bad("경로가 허용된 소스 루트(analyzer.source.allowed-local-roots) 밖에 있습니다: " + path);
        }
        return p;
    }

    private void checkRefs(String code, Long selfId, Map<String, Object> v) {
        if ("LOCAL".equals(v.get("vcsType"))) {
            checkLocalPath((String) v.get("localPath"));
        }
        Long link = num(v.get("linkSourceId"));
        if (link == null) {
            return;
        }
        if (link.equals(selfId)) {
            throw bad("자기 자신을 연결할 수 없습니다");
        }
        List<Map<String, Object>> r = jdbc.queryForList("SELECT SOURCE_ROLE FROM TB_SYS_SOURCE WHERE SOURCE_ID = :id AND SYSTEM_CODE = :c",
                new MapSqlParameterSource("id", link).addValue("c", code));
        if (r.isEmpty()) {
            throw bad("연결할 소스 단위 #" + link + "이(가) 이 시스템에 없습니다");
        }
        String role = str(r.get(0), "SOURCE_ROLE");
        if (!"BACKEND".equals(role) && !"FULL".equals(role) && !"COMMON".equals(role)) {
            throw bad("연결할 소스 단위는 BACKEND·FULL·COMMON 역할이어야 합니다 (현재 " + role + ")");
        }
    }

    private void checkName(String code, Long selfId, String name) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM TB_SYS_SOURCE WHERE SYSTEM_CODE = :c AND SOURCE_NAME = :n"
                        + (selfId == null ? "" : " AND SOURCE_ID <> :id"),
                new MapSqlParameterSource("c", code).addValue("n", name).addValue("id", selfId), Integer.class);
        if (n != null && n > 0) {
            throw new AnalyzerException(ErrorCode.API_002, "같은 이름의 소스 단위가 이미 있습니다: " + name);
        }
    }

    private void requireSystem(String code) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM TB_SYS_SYSTEM WHERE SYSTEM_CODE = :c", new MapSqlParameterSource("c", code), Integer.class);
        if (n == null || n == 0) {
            throw notFound("시스템을 찾을 수 없습니다: " + code);
        }
    }

    private Map<String, Object> row(String code, long id) {
        List<Map<String, Object>> r = jdbc.queryForList("SELECT S.*, L.SOURCE_NAME AS LINK_NAME FROM TB_SYS_SOURCE S "
                + "LEFT JOIN TB_SYS_SOURCE L ON L.SOURCE_ID = S.LINK_SOURCE_ID WHERE S.SOURCE_ID = :id AND S.SYSTEM_CODE = :c",
                new MapSqlParameterSource("id", id).addValue("c", code));
        if (r.isEmpty()) {
            throw notFound("소스 단위 #" + id + "을(를) 찾을 수 없습니다");
        }
        return r.get(0);
    }

    private Map<String, Object> one(String code, long id) {
        return list(code, true).stream().filter(s -> Long.valueOf(id).equals(s.get("sourceId"))).findFirst()
                .orElseGet(() -> view(row(code, id)));
    }

    private static MapSqlParameterSource params(Map<String, Object> v) {
        MapSqlParameterSource p = new MapSqlParameterSource();
        v.forEach(p::addValue);
        return p;
    }

    static Map<String, Object> view(Map<String, Object> r) {
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("sourceId", num(r, "SOURCE_ID"));
        v.put("systemCode", r.get("SYSTEM_CODE"));
        v.put("sourceName", r.get("SOURCE_NAME"));
        v.put("sourceRole", r.get("SOURCE_ROLE"));
        v.put("vcsType", r.get("VCS_TYPE"));
        v.put("repoUrl", r.get("REPO_URL"));
        v.put("branch", r.get("BRANCH"));
        v.put("localPath", r.get("LOCAL_PATH"));
        v.put("excludeDirs", r.get("EXCLUDE_DIRS"));
        v.put("includeTestYn", r.get("INCLUDE_TEST_YN"));
        v.put("libDirs", r.get("LIB_DIRS"));
        v.put("charset", r.get("CHARSET"));
        v.put("linkSourceId", num(r, "LINK_SOURCE_ID"));
        v.put("linkSourceName", r.get("LINK_NAME"));
        v.put("sortNo", num(r, "SORT_NO"));
        v.put("useYn", r.get("USE_YN"));
        v.put("runKind", RUN_KIND.get(str(r, "SOURCE_ROLE")));
        return v;
    }
}
