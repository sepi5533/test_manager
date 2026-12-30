package com.testmanager.analyzer.system;

import static com.testmanager.analyzer.system.SysValues.bad;
import static com.testmanager.analyzer.system.SysValues.notFound;
import static com.testmanager.analyzer.system.SysValues.num;
import static com.testmanager.analyzer.system.SysValues.str;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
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

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.frontend.menu.DbMenuSource;
import com.testmanager.analyzer.frontend.menu.FileMenuSource;
import com.testmanager.analyzer.frontend.menu.MenuExtractor;
import com.testmanager.analyzer.frontend.menu.MenuRows;
import com.testmanager.analyzer.frontend.menu.SqlInsertReader;
import com.testmanager.analyzer.frontend.model.MenuFact;
import com.testmanager.analyzer.source.CharsetDetector;
import com.testmanager.analyzer.workbench.TargetSqlService;

/**
 * Menu source of a system (system_info_manager 5.2, TB_SYS_MENU_SOURCE): how the menu list is obtained (DB query, CSV,
 * SQL INSERT scripts, none), the column map, menu type labels and the SCR numbering order. Preview reads the menus
 * with the current (or unsaved) settings; load stores them as the system's menu CSV ({workspace}/menus/{code}.csv),
 * which the next screen-analysis RUN reads. Values from the screen are checked before use; DB queries run read-only.
 */
@Service
public class SystemMenuSourceService {

    static final List<String> TYPES = List.of("DB_QUERY", "FILE_CSV", "FILE_SQL", "SCREEN_EXTRACT", "NONE");
    static final List<String> ORDER_RULES = List.of("SOURCE", "TREE", "TYPE_TREE", "MENU_ID");
    static final String DEFAULT_SQL_PATTERN = "**/INSERT_*MENU*.sql";
    private static final int MAX_SQL_FILES = 300;
    private static final long MAX_SQL_BYTES = 30L * 1024 * 1024;
    private static final int PREVIEW_ROWS = 2000;

    private final NamedParameterJdbcTemplate jdbc;
    private final AnalyzerProperties props;
    private final TargetSqlService targetSql;
    private final SystemSecretService secrets;

    public SystemMenuSourceService(DataSource dataSource, AnalyzerProperties props, TargetSqlService targetSql, SystemSecretService secrets) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.props = props;
        this.targetSql = targetSql;
        this.secrets = secrets;
    }

    /** Settings as the screen edits them. */
    public record Settings(String sourceType, Long envId, String queryText, Long fileSourceId, String filePattern, String fileName,
                           Map<String, Object> columnMap, List<Map<String, String>> menuTypeLabels, String orderRule, String leafOnlyYn,
                           String dbUrl, String dbUsername, String dbPassword, Map<String, Object> extractRule) {

        /** dbPassword: typed on the screen for this request only (never stored here, never printed). */
        @Override
        public String toString() {
            return "Settings[" + sourceType + ", env=" + envId + ", db=" + dbUrl + " " + dbUsername + ", order=" + orderRule + "]";
        }

        Map<String, String> labels() {
            Map<String, String> m = new LinkedHashMap<>();
            if (menuTypeLabels != null) {
                for (Map<String, String> l : menuTypeLabels) {
                    if (l.get("code") != null) {
                        m.put(l.get("code"), l.get("name") == null || l.get("name").isBlank() ? l.get("code") : l.get("name"));
                    }
                }
            }
            return m;
        }
    }

    record Loaded(List<MenuFact> menus, Map<String, Object> info) {
    }

    // ------------------------------------------------------------ read / save

    public Map<String, Object> get(String code) {
        requireSystem(code);
        Map<String, Object> out = new LinkedHashMap<>();
        Map<String, Object> row = row(code);
        out.put("systemCode", code);
        out.put("registered", row != null);
        out.put("settings", row == null ? null : view(row));
        Path stored = storeFile(code);
        Map<String, Object> st = new LinkedHashMap<>();
        st.put("exists", Files.isRegularFile(stored));
        st.put("path", "menus/" + code + ".csv");
        if (Files.isRegularFile(stored)) {
            try {
                st.put("updatedAt", Files.getLastModifiedTime(stored).toInstant().toString());
                List<MenuFact> menus = FileMenuSource.parse(decode(Files.readAllBytes(stored), code), stored.getFileName().toString());
                st.putAll(MenuRows.check(menus));
            } catch (IOException | RuntimeException e) {
                st.put("error", Texts.cut(e.getMessage(), 300));
            }
        }
        out.put("stored", st);
        Long envId = row == null ? null : num(row, "ENV_ID");
        String ownUrl = row == null ? null : str(row, "DB_URL");
        out.put("dbTarget", ownUrl != null ? "직접 접속 " + ownUrl + " (" + str(row, "DB_USERNAME") + ")" : targetSql.target(code, envId).label());
        out.put("dbPasswordStored", secrets.value(code, SystemSecretService.MENU_DB_PASSWORD) != null);
        out.put("sqlSources", jdbc.queryForList("SELECT SOURCE_ID, SOURCE_NAME, LOCAL_PATH, SOURCE_ROLE FROM TB_SYS_SOURCE WHERE SYSTEM_CODE = :c "
                + "AND USE_YN = 'Y' AND VCS_TYPE = 'LOCAL' ORDER BY CASE SOURCE_ROLE WHEN 'SQL' THEN 0 ELSE 1 END, SORT_NO, SOURCE_ID",
                new MapSqlParameterSource("c", code)).stream().map(r -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("sourceId", num(r, "SOURCE_ID"));
                    m.put("sourceName", str(r, "SOURCE_NAME"));
                    m.put("role", str(r, "SOURCE_ROLE"));
                    m.put("localPath", str(r, "LOCAL_PATH"));
                    return m;
                }).toList());
        out.put("envs", jdbc.queryForList("SELECT ENV_ID, ENV_NAME, DB_MODE FROM TB_TEST_ENV WHERE PROJECT_CODE = :c AND USE_YN = 'Y' ORDER BY ENV_NAME",
                new MapSqlParameterSource("c", code)).stream().map(r -> Map.<String, Object>of("envId", num(r, "ENV_ID"),
                "envName", str(r, "ENV_NAME"), "dbMode", String.valueOf(r.get("DB_MODE")))).toList());
        return out;
    }

    public Map<String, Object> save(String code, Map<String, Object> body, String user) {
        requireSystem(code);
        String u = SysValues.requireUser(user);
        Settings s = settings(code, body, row(code));
        MapSqlParameterSource p = new MapSqlParameterSource("c", code).addValue("t", s.sourceType()).addValue("env", s.envId())
                .addValue("q", s.queryText()).addValue("fs", s.fileSourceId()).addValue("fp", s.filePattern()).addValue("fn", s.fileName())
                .addValue("cm", s.columnMap() == null || s.columnMap().isEmpty() ? null : JsonUtil.toJson(s.columnMap()))
                .addValue("ml", s.menuTypeLabels() == null || s.menuTypeLabels().isEmpty() ? null : JsonUtil.toJson(s.menuTypeLabels()))
                .addValue("o", s.orderRule()).addValue("l", s.leafOnlyYn()).addValue("sp", "menus/" + code + ".csv").addValue("u", u)
                .addValue("du", s.dbUrl()).addValue("dn", s.dbUsername())
                .addValue("xr", s.extractRule() == null ? null : JsonUtil.toJson(s.extractRule()));
        boolean storedPw = secrets.value(code, SystemSecretService.MENU_DB_PASSWORD) != null;
        if (s.dbUrl() != null && s.dbPassword() == null && !storedPw) {
            throw bad("직접 접속에는 DB 비밀번호가 필요합니다");
        }
        if (row(code) == null) {
            jdbc.update("INSERT INTO TB_SYS_MENU_SOURCE (SYSTEM_CODE, SOURCE_TYPE, ENV_ID, QUERY_TEXT, FILE_SOURCE_ID, FILE_PATTERN, FILE_NAME, "
                    + "STORE_PATH, COLUMN_MAP_JSON, MENU_TYPE_LABELS, ORDER_RULE, LEAF_ONLY_YN, DB_URL, DB_USERNAME, EXTRACT_RULE_JSON, REG_ID) VALUES (:c, :t, :env, :q, :fs, :fp, :fn, :sp, "
                    + "JSON(:cm), JSON(:ml), :o, :l, :du, :dn, JSON(:xr), :u)", p);
        } else {
            jdbc.update("UPDATE TB_SYS_MENU_SOURCE SET SOURCE_TYPE = :t, ENV_ID = :env, QUERY_TEXT = :q, FILE_SOURCE_ID = :fs, FILE_PATTERN = :fp, "
                    + "FILE_NAME = NVL(:fn, FILE_NAME), STORE_PATH = :sp, COLUMN_MAP_JSON = JSON(:cm), MENU_TYPE_LABELS = JSON(:ml), "
                    + "ORDER_RULE = :o, LEAF_ONLY_YN = :l, DB_URL = :du, DB_USERNAME = :dn, EXTRACT_RULE_JSON = JSON(:xr), MOD_ID = :u, MOD_DT = SYSTIMESTAMP WHERE SYSTEM_CODE = :c", p);
        }
        if (s.dbUrl() != null && s.dbPassword() != null) {
            secrets.put(code, SystemSecretService.MENU_DB_PASSWORD, s.dbPassword(), u);
        } else if (s.dbUrl() == null && storedPw) {
            secrets.put(code, SystemSecretService.MENU_DB_PASSWORD, null, u); // back to an environment DB: drop the own account
        }
        Map<String, Object> out = get(code);
        out.put("message", "저장했습니다. 메뉴 유형·정렬 규칙은 다음 화면 분석 RUN부터 적용되고, 메뉴 목록은 [불러오기]를 해야 바뀝니다.");
        return out;
    }

    // ------------------------------------------------------------ preview / load

    /**
     * Menus read with the saved settings, overlaid with the unsaved values in body (so the screen can try before
     * saving): counts, tree check, menu types and the first rows.
     */
    public Map<String, Object> preview(String code, Map<String, Object> body, byte[] file, String fileName, String user) {
        requireSystem(code);
        Settings s = settings(code, body == null ? Map.of() : body, row(code));
        Loaded l = read(code, s, file, fileName, SysValues.requireUser(user));
        Map<String, Object> out = new LinkedHashMap<>(l.info());
        out.putAll(MenuRows.check(l.menus()));
        List<Map<String, Object>> sample = new ArrayList<>();
        for (MenuFact m : treeOrder(l.menus())) {
            if (sample.size() >= PREVIEW_ROWS) {
                break;
            }
            sample.add(menuView(m));
        }
        out.put("sample", sample);
        Map<String, Object> diff = storedDiff(code, l.menus());
        if (diff != null) {
            out.put("diff", diff);
        }
        if ("SCREEN_EXTRACT".equals(s.sourceType())) {
            out.put("csv", MenuRows.csv(l.menus())); // to correct and confirm (load with the edited file)
        }
        return out;
    }

    /** Reads the menus with the saved settings and stores them as the system's menu CSV for the next RUN. */
    public Map<String, Object> load(String code, byte[] file, String fileName, String user) {
        requireSystem(code);
        String u = SysValues.requireUser(user);
        Map<String, Object> row = row(code);
        if (row == null) {
            throw bad("메뉴 출처를 먼저 저장하세요");
        }
        Settings s = settings(code, Map.of(), row);
        Loaded l = read(code, s, file, fileName, u);
        if (!"NONE".equals(s.sourceType())) {
            if (l.menus().isEmpty()) {
                throw bad("메뉴 행을 찾지 못했습니다 (메뉴ID·메뉴명 열 필요) - 미리보기로 열 매핑을 확인하세요");
            }
            Path f = storeFile(code);
            try {
                Files.createDirectories(f.getParent());
                Files.writeString(f, MenuRows.csv(l.menus()), StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw bad("메뉴 파일 저장 실패: " + e.getMessage());
            }
        }
        jdbc.update("UPDATE TB_SYS_MENU_SOURCE SET LAST_LOADED_AT = SYSTIMESTAMP, LAST_LOADED_ROWS = :n, LAST_LOADED_BY = :u, "
                + "FILE_NAME = NVL(:fn, FILE_NAME) WHERE SYSTEM_CODE = :c", new MapSqlParameterSource("c", code).addValue("n", l.menus().size())
                .addValue("u", u).addValue("fn", "FILE_CSV".equals(s.sourceType()) && fileName != null ? Texts.cut(fileName, 300) : null));
        Map<String, Object> out = new LinkedHashMap<>(l.info());
        out.putAll(MenuRows.check(l.menus()));
        out.put("loaded", l.menus().size());
        out.put("message", "NONE".equals(s.sourceType()) ? "메뉴 없음으로 설정했습니다 (다음 RUN부터 메뉴를 읽지 않음)"
                : "메뉴 " + l.menus().size() + "건을 저장했습니다. 다음 화면 분석 RUN부터 적용됩니다.");
        return out;
    }

    Loaded read(String code, Settings s, byte[] file, String fileName, String user) {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("sourceType", s.sourceType());
        List<Map<String, String>> rows;
        String ref;
        switch (s.sourceType()) {
            case "NONE" -> {
                return new Loaded(List.of(), info);
            }
            case "SCREEN_EXTRACT" -> {
                if (file != null && file.length > 0) { // the extraction a person corrected and confirmed (CSV)
                    rows = MenuRows.csvRows(decode(file, code));
                    ref = fileName == null ? "edited.csv" : fileName;
                    info.put("edited", true);
                } else {
                    rows = extract(code, s, info);
                    ref = null;
                }
                info.put("columns", rows.isEmpty() ? List.of() : rows.get(0).keySet().stream().filter(c -> !c.startsWith("__")).toList());
            }
            case "DB_QUERY" -> {
                TargetSqlService.Target t = dbTarget(code, s);
                info.put("dbTarget", t.label());
                Map<String, Object> r = targetSql.executeCapped(s.queryText(), Map.of(), TargetSqlService.MENU_MAX_ROWS, user, t);
                rows = new ArrayList<>();
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> cols = (List<Map<String, Object>>) r.get("columns");
                @SuppressWarnings("unchecked")
                List<List<Object>> data = (List<List<Object>>) r.get("rows");
                for (List<Object> d : data) {
                    Map<String, String> m = new LinkedHashMap<>();
                    for (int i = 0; i < cols.size() && i < d.size(); i++) {
                        m.put(String.valueOf(cols.get(i).get("name")), d.get(i) == null ? null : String.valueOf(d.get(i)));
                    }
                    rows.add(m);
                }
                info.put("columns", cols.stream().map(c -> c.get("name")).toList());
                info.put("elapsedMs", r.get("elapsedMs"));
                if (Boolean.TRUE.equals(r.get("truncated"))) {
                    throw bad("메뉴 행이 " + TargetSqlService.MENU_MAX_ROWS + "건 이상입니다 - 조건을 좁혀 주세요");
                }
                ref = "query";
            }
            case "FILE_CSV" -> {
                String text;
                if (file != null && file.length > 0) {
                    if (fileName != null && fileName.toLowerCase(Locale.ROOT).matches(".*\\.xlsx?$")) {
                        throw bad("엑셀은 CSV(UTF-8)로 저장해 올려 주세요");
                    }
                    text = decode(file, code);
                    ref = fileName == null ? "upload.csv" : fileName;
                } else {
                    Path f = storeFile(code);
                    if (!Files.isRegularFile(f)) {
                        throw bad("CSV 파일을 선택하세요");
                    }
                    try {
                        text = decode(Files.readAllBytes(f), code);
                    } catch (IOException e) {
                        throw bad("저장된 메뉴 파일을 읽지 못했습니다: " + e.getMessage());
                    }
                    ref = s.fileName() != null ? s.fileName() : f.getFileName().toString();
                    info.put("fromStoredFile", true);
                }
                rows = MenuRows.csvRows(text);
                info.put("columns", rows.isEmpty() ? List.of() : List.copyOf(rows.get(0).keySet()));
            }
            case "FILE_SQL" -> {
                Map<String, SqlInsertReader.Table> tables = readScripts(code, s, info);
                Object tableOpt = s.columnMap() == null ? null : s.columnMap().get("_table");
                String table = tableOpt instanceof String t && !t.isBlank() ? t.strip().toUpperCase(Locale.ROOT) : MenuRows.guessMenuTable(tables);
                Map<String, Object> tinfo = new LinkedHashMap<>();
                tables.forEach((k, v) -> tinfo.put(k, v.rows().size()));
                info.put("tables", tinfo);
                info.put("menuTable", table);
                if (table == null || !tables.containsKey(table)) {
                    throw bad("스크립트에서 메뉴 테이블을 찾지 못했습니다" + (table == null ? "" : ": " + table)
                            + " (열 매핑의 _table로 지정, 읽은 테이블: " + String.join(", ", tables.keySet()) + ")");
                }
                rows = tables.get(table).rows();
                MenuRows.UrlJoin join = MenuRows.UrlJoin.of(s.columnMap() == null ? null : s.columnMap().get("_urlJoin"));
                if (join != null) {
                    rows = MenuRows.joinUrls(rows, tables, join);
                    info.put("urlJoin", join.linkTable() + " → " + join.targetTable() + "." + join.urlColumn());
                }
                info.put("columns", rows.isEmpty() ? List.of() : rows.get(0).keySet().stream().filter(c -> !c.startsWith("__")).toList());
                ref = null; // each row keeps its script file
            }
            default -> throw bad("알 수 없는 메뉴 출처: " + s.sourceType());
        }
        info.put("rawRows", rows.size());
        List<MenuFact> menus = MenuRows.toMenus(rows, s.columnMap(), s.labels(), "FILE", ref);
        return new Loaded(menus, info);
    }

    /** Menu rows taken from the screen sources of the source unit (design 6.5). */
    private List<Map<String, String>> extract(String code, Settings s, Map<String, Object> info) {
        Map<String, Object> src = s.fileSourceId() == null ? null : first(jdbc.queryForList("SELECT LOCAL_PATH, EXCLUDE_DIRS, VCS_TYPE "
                + "FROM TB_SYS_SOURCE WHERE SOURCE_ID = :id AND SYSTEM_CODE = :c", new MapSqlParameterSource("id", s.fileSourceId()).addValue("c", code)));
        if (src == null || str(src, "LOCAL_PATH") == null || !"LOCAL".equals(str(src, "VCS_TYPE"))) {
            throw bad("화면 소스가 있는 소스 단위(LOCAL)를 선택하세요");
        }
        Path root = Path.of(str(src, "LOCAL_PATH"));
        if (!Files.isDirectory(root)) {
            throw bad("소스 단위 폴더가 없습니다: " + root);
        }
        Set<String> exclude = new HashSet<>();
        props.getSource().getExcludeDirs().forEach(d -> exclude.add(d.toLowerCase(Locale.ROOT)));
        SysValues.list(str(src, "EXCLUDE_DIRS")).forEach(d -> exclude.add(d.toLowerCase(Locale.ROOT)));
        Map<String, Object> rule = s.extractRule();
        String kind = String.valueOf(rule.get("kind"));
        info.put("extractKind", kind);
        List<Map<String, String>> rows = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        if ("REACT_ROUTES".equals(kind)) {
            List<String[]> routes = new ArrayList<>();
            try {
                com.testmanager.analyzer.frontend.adapter.FrontendInventory inv = com.testmanager.analyzer.frontend.FrontendAnalyzer.inventory(root,
                        List.copyOf(exclude), java.nio.charset.StandardCharsets.UTF_8);
                com.testmanager.analyzer.frontend.react.ReactAdapter ra = new com.testmanager.analyzer.frontend.react.ReactAdapter(props.getFrontend());
                com.testmanager.analyzer.model.IssueCollector issues = new com.testmanager.analyzer.model.IssueCollector("FE", 50);
                var cfg = ra.readConfig(inv, issues);
                java.util.concurrent.atomic.AtomicLong ids = new java.util.concurrent.atomic.AtomicLong();
                for (var sc : ra.discoverScreens(inv, cfg, ids::incrementAndGet, issues)) {
                    if (sc.getRoutePath() != null) {
                        routes.add(new String[] {sc.getRoutePath(), sc.getComponentName() != null ? sc.getComponentName() : sc.getFileName()});
                    }
                }
                issues.issues().stream().limit(5).forEach(x -> problems.add(x.getMessage()));
            } catch (IOException | RuntimeException e) {
                throw bad("React 라우트를 읽지 못했습니다: " + e.getMessage());
            }
            MenuExtractor.Result r = MenuExtractor.routes(routes, "routes", "R");
            rows.addAll(r.rows());
            problems.addAll(r.problems());
        } else {
            @SuppressWarnings("unchecked")
            List<String> globs = (List<String>) rule.get("files");
            List<Path> files = new ArrayList<>();
            List<PathMatcher> matchers = new ArrayList<>();
            for (String g : globs) {
                matchers.add(FileSystems.getDefault().getPathMatcher("glob:" + g));
                if (g.startsWith("**/")) {
                    matchers.add(FileSystems.getDefault().getPathMatcher("glob:" + g.substring(3)));
                }
            }
            try {
                Files.walkFileTree(root, new SimpleFileVisitor<>() {
                    @Override
                    public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                        return !dir.equals(root) && exclude.contains(dir.getFileName().toString().toLowerCase(Locale.ROOT))
                                ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
                    }

                    @Override
                    public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                        Path rel = root.relativize(file);
                        if (files.size() < 50 && attrs.size() < 5_000_000 && matchers.stream().anyMatch(m -> m.matches(rel))) {
                            files.add(file);
                        }
                        return FileVisitResult.CONTINUE;
                    }

                    @Override
                    public FileVisitResult visitFileFailed(Path file, IOException exc) {
                        return FileVisitResult.CONTINUE;
                    }
                });
            } catch (IOException e) {
                throw bad("화면 소스를 읽지 못했습니다: " + e.getMessage());
            }
            if (files.isEmpty()) {
                throw bad("추출 규칙의 파일 패턴에 맞는 파일이 없습니다: " + String.join(", ", globs));
            }
            List<Map<String, Object>> fileInfo = new ArrayList<>();
            boolean dynamic = false;
            for (int i = 0; i < files.size(); i++) {
                Path f = files.get(i);
                String rel = root.relativize(f).toString().replace('\\', '/');
                String text;
                try {
                    text = decode(Files.readAllBytes(f), code);
                } catch (IOException e) {
                    problems.add(rel + ": 읽기 실패 " + e.getMessage());
                    continue;
                }
                String prefix = files.size() == 1 ? "M" : "M" + (i + 1) + "_";
                MenuExtractor.Result r = "MENU_JSON".equals(kind) ? MenuExtractor.menuJson(text, rel, prefix)
                        : MenuExtractor.jspLinks(text, rel, String.valueOf(rule.get("urlAttr")), prefix);
                rows.addAll(r.rows());
                problems.addAll(r.problems());
                dynamic |= r.dynamic();
                fileInfo.add(Map.of("file", rel, "rows", r.rows().size()));
            }
            info.put("files", fileInfo);
            info.put("dynamic", dynamic);
        }
        info.put("problems", problems);
        if (rows.isEmpty()) {
            throw bad("화면 소스에서 메뉴를 찾지 못했습니다" + (problems.isEmpty() ? "" : ": " + String.join(" / ", problems)));
        }
        return rows;
    }

    /** Added / removed / changed menus against the stored menu file (shown before a reload). */
    /** The loaded menus as a CSV to fill in the missing entry URLs and load again as FILE_CSV. */
    public String exportCsv(String code) {
        requireSystem(code);
        Path f = storeFile(code);
        if (!Files.isRegularFile(f)) {
            throw notFound("불러온 메뉴가 없습니다. 먼저 [저장]하고 [불러오기]하세요");
        }
        try {
            return MenuRows.exportCsv(treeOrder(FileMenuSource.parse(decode(Files.readAllBytes(f), code), f.getFileName().toString())));
        } catch (IOException e) {
            throw bad("메뉴 파일을 읽지 못했습니다: " + e.getMessage());
        }
    }

    private Map<String, Object> storedDiff(String code, List<MenuFact> menus) {
        Path f = storeFile(code);
        if (!Files.isRegularFile(f)) {
            return null;
        }
        List<MenuFact> old;
        try {
            old = FileMenuSource.parse(decode(Files.readAllBytes(f), code), f.getFileName().toString());
        } catch (IOException | RuntimeException e) {
            return null;
        }
        Map<String, MenuFact> before = new LinkedHashMap<>();
        old.forEach(m -> before.put(m.getMenuId(), m));
        List<String> added = new ArrayList<>();
        List<String> changed = new ArrayList<>();
        for (MenuFact m : menus) {
            MenuFact o = before.remove(m.getMenuId());
            if (o == null) {
                added.add(m.getMenuId() + " " + m.getMenuName());
            } else if (!java.util.Objects.equals(o.getMenuName(), m.getMenuName()) || !java.util.Objects.equals(o.getEntryUrl(), m.getEntryUrl())
                    || !java.util.Objects.equals(o.getParentMenuId(), m.getParentMenuId())) {
                changed.add(m.getMenuId() + " " + m.getMenuName());
            }
        }
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("stored", old.size());
        d.put("added", added.size());
        d.put("removed", before.size());
        d.put("changed", changed.size());
        d.put("addedExamples", added.stream().limit(10).toList());
        d.put("removedExamples", before.values().stream().limit(10).map(m -> m.getMenuId() + " " + m.getMenuName()).toList());
        d.put("changedExamples", changed.stream().limit(10).toList());
        return d;
    }

    /** INSERT rows of the scripts matching the pattern under the source unit's local folder. */
    private Map<String, SqlInsertReader.Table> readScripts(String code, Settings s, Map<String, Object> info) {
        Map<String, Object> src = s.fileSourceId() == null ? null : first(jdbc.queryForList("SELECT LOCAL_PATH, EXCLUDE_DIRS, CHARSET, VCS_TYPE "
                + "FROM TB_SYS_SOURCE WHERE SOURCE_ID = :id AND SYSTEM_CODE = :c", new MapSqlParameterSource("id", s.fileSourceId()).addValue("c", code)));
        if (src == null || str(src, "LOCAL_PATH") == null || !"LOCAL".equals(str(src, "VCS_TYPE"))) {
            throw bad("스크립트가 있는 소스 단위(LOCAL)를 선택하세요");
        }
        Path root = Path.of(str(src, "LOCAL_PATH"));
        if (!Files.isDirectory(root)) {
            throw bad("소스 단위 폴더가 없습니다: " + root);
        }
        String pattern = s.filePattern() == null ? DEFAULT_SQL_PATTERN : s.filePattern();
        PathMatcher m = FileSystems.getDefault().getPathMatcher("glob:" + pattern);
        PathMatcher mNoDir = pattern.startsWith("**/") ? FileSystems.getDefault().getPathMatcher("glob:" + pattern.substring(3)) : null;
        Set<String> exclude = new HashSet<>();
        props.getSource().getExcludeDirs().forEach(d -> exclude.add(d.toLowerCase(Locale.ROOT)));
        SysValues.list(str(src, "EXCLUDE_DIRS")).forEach(d -> exclude.add(d.toLowerCase(Locale.ROOT)));
        List<Path> files = new ArrayList<>();
        try {
            Files.walkFileTree(root, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                    return !dir.equals(root) && exclude.contains(dir.getFileName().toString().toLowerCase(Locale.ROOT))
                            ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    Path rel = root.relativize(file);
                    if (m.matches(rel) || mNoDir != null && rel.getNameCount() == 1 && mNoDir.matches(rel)) {
                        files.add(file);
                    }
                    return files.size() > MAX_SQL_FILES ? FileVisitResult.TERMINATE : FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            throw bad("스크립트 폴더를 읽지 못했습니다: " + e.getMessage());
        }
        if (files.isEmpty()) {
            throw bad("패턴에 맞는 스크립트가 없습니다: " + pattern + " (" + root + ")");
        }
        if (files.size() > MAX_SQL_FILES) {
            throw bad("패턴에 맞는 파일이 " + MAX_SQL_FILES + "개를 넘습니다 - 패턴을 좁혀 주세요");
        }
        files.sort(Comparator.comparing(Path::toString));
        Charset fallback = charset(code, str(src, "CHARSET"));
        Map<String, SqlInsertReader.Table> tables = new LinkedHashMap<>();
        List<Map<String, Object>> fileInfo = new ArrayList<>();
        long total = 0;
        for (Path f : files) {
            try {
                long size = Files.size(f);
                total += size;
                if (total > MAX_SQL_BYTES) {
                    throw bad("스크립트 합계가 " + (MAX_SQL_BYTES >> 20) + "MB를 넘습니다 - 패턴을 좁혀 주세요");
                }
                String rel = root.relativize(f).toString().replace('\\', '/');
                int n = SqlInsertReader.read(CharsetDetector.decode(Files.readAllBytes(f), fallback).text(), rel, tables);
                fileInfo.add(Map.of("file", rel, "insertRows", n));
            } catch (IOException e) {
                throw bad("스크립트를 읽지 못했습니다: " + f + " - " + e.getMessage());
            }
        }
        info.put("files", fileInfo);
        return tables;
    }

    // ------------------------------------------------------------ settings

    @SuppressWarnings("unchecked")
    Settings settings(String code, Map<String, Object> body, Map<String, Object> row) {
        Map<String, Object> cur = row == null ? Map.of() : view(row);
        Map<String, Object> b = new LinkedHashMap<>(cur);
        body.forEach((k, v) -> {
            if (v != null || b.containsKey(k)) {
                b.put(k, v);
            }
        });
        String type = SysValues.oneOf(b, "sourceType", TYPES, "메뉴 출처");
        if (type == null) {
            throw bad("메뉴 출처(sourceType)를 고르세요: " + String.join(", ", TYPES));
        }
        Long envId = SysValues.id(b, "envId");
        if (envId != null) {
            Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM TB_TEST_ENV WHERE ENV_ID = :e AND PROJECT_CODE = :c",
                    new MapSqlParameterSource("e", envId).addValue("c", code), Integer.class);
            if (n == null || n == 0) {
                throw bad("실행 환경 #" + envId + "은(는) 이 시스템의 것이 아닙니다");
            }
        }
        String query = b.get("queryText") == null ? null : String.valueOf(b.get("queryText")).strip();
        if ("DB_QUERY".equals(type) && (query == null || query.isEmpty() || !DbMenuSource.isSingleSelect(query))) {
            throw bad("DB 조회는 읽기 전용 SELECT 1문장이 필요합니다");
        }
        if (query != null && query.length() > 20000) {
            throw bad("조회 SQL은 20000자 이내입니다");
        }
        Long fileSource = SysValues.id(b, "fileSourceId");
        if ("FILE_SQL".equals(type) || "SCREEN_EXTRACT".equals(type)) {
            if (fileSource == null) {
                throw bad("FILE_SQL".equals(type) ? "FILE_SQL은 스크립트가 있는 소스 단위(fileSourceId)가 필요합니다"
                        : "화면 소스 추출은 화면 소스가 있는 소스 단위(fileSourceId)가 필요합니다");
            }
            Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM TB_SYS_SOURCE WHERE SOURCE_ID = :s AND SYSTEM_CODE = :c",
                    new MapSqlParameterSource("s", fileSource).addValue("c", code), Integer.class);
            if (n == null || n == 0) {
                throw bad("소스 단위 #" + fileSource + "은(는) 이 시스템의 것이 아닙니다");
            }
        }
        String pattern = SysValues.text(b, "filePattern", 500, "파일 패턴");
        if ("FILE_SQL".equals(type) && pattern == null) {
            pattern = DEFAULT_SQL_PATTERN;
        }
        Map<String, Object> columnMap = null;
        Object cm = b.get("columnMap");
        if (cm instanceof String text && !text.isBlank()) {
            try {
                cm = JsonUtil.toMap(text);
            } catch (RuntimeException e) {
                throw bad("열 매핑은 JSON 객체여야 합니다");
            }
        }
        if (cm instanceof Map<?, ?> map && !map.isEmpty()) {
            columnMap = new LinkedHashMap<>();
            for (Map.Entry<?, ?> e : map.entrySet()) {
                String k = String.valueOf(e.getKey()).strip();
                Object v = e.getValue();
                if (k.equals("_urlJoin")) {
                    if (!(v instanceof Map<?, ?>) || MenuRows.UrlJoin.of(v) == null) {
                        throw bad("_urlJoin에는 linkTable, linkKeyColumn, targetTable, urlColumn이 필요합니다");
                    }
                } else if (!(v instanceof String) && v != null) {
                    throw bad("열 매핑 값은 원본 열 이름(문자열)이어야 합니다: " + k);
                }
                columnMap.put(k, v);
            }
        } else if (cm != null && !(cm instanceof Map<?, ?>) && !(cm instanceof String)) {
            throw bad("열 매핑은 JSON 객체여야 합니다");
        }
        List<Map<String, String>> labels = new ArrayList<>();
        Object ml = b.get("menuTypeLabels");
        if (ml instanceof String text && !text.isBlank()) {
            try {
                ml = JsonUtil.toList(text);
            } catch (RuntimeException e) {
                throw bad("메뉴 유형은 [{code, name}] 목록이어야 합니다");
            }
        }
        if (ml instanceof List<?> list) {
            Set<String> codes = new HashSet<>();
            for (Object o : list) {
                if (!(o instanceof Map<?, ?> m) || m.get("code") == null || String.valueOf(m.get("code")).isBlank()) {
                    throw bad("메뉴 유형은 [{code, name}] 목록이어야 합니다");
                }
                String c = Texts.cut(String.valueOf(m.get("code")).strip(), 100);
                if (!codes.add(c)) {
                    throw bad("메뉴 유형 코드가 중복됩니다: " + c);
                }
                Map<String, String> l = new LinkedHashMap<>();
                l.put("code", c);
                l.put("name", m.get("name") == null || String.valueOf(m.get("name")).isBlank() ? c : Texts.cut(String.valueOf(m.get("name")).strip(), 100));
                labels.add(l);
            }
        }
        String dbUrl = null;
        String dbUser = null;
        String dbPassword = null;
        if ("DB_QUERY".equals(type)) {
            dbUrl = SysValues.text(b, "dbUrl", 1000, "JDBC URL");
            dbUser = SysValues.text(b, "dbUsername", 100, "DB 사용자");
            if (dbUrl != null && (!dbUrl.startsWith("jdbc:") || dbUrl.matches(".*\s.*"))) {
                throw bad("JDBC URL은 jdbc: 로 시작하고 공백이 없어야 합니다 (예: jdbc:oracle:thin:@//host:1521/SERVICE)");
            }
            if (dbUrl != null && dbUser == null) {
                throw bad("직접 접속에는 DB 사용자가 필요합니다");
            }
            Object pw = body.get("dbPassword");
            if (pw instanceof String p && !p.isEmpty()) {
                if (p.length() > 1000) {
                    throw bad("DB 비밀번호는 1000자 이내입니다");
                }
                dbPassword = p;
            }
        }
        Map<String, Object> extract = null;
        if ("SCREEN_EXTRACT".equals(type)) {
            extract = extractRule(b.get("extractRule"));
        }
        String order = SysValues.oneOf(b, "orderRule", ORDER_RULES, "정렬 규칙");
        String leaf = SysValues.yn(b, "leafOnlyYn", "Y");
        return new Settings(type, envId, "DB_QUERY".equals(type) ? query : query == null || query.isEmpty() ? null : query,
                fileSource, pattern, SysValues.text(b, "fileName", 300, "파일명"), columnMap, labels,
                order == null ? "TYPE_TREE" : order, leaf, dbUrl, dbUser, dbPassword, extract);
    }

    static final List<String> EXTRACT_KINDS = List.of("JSP_LINKS", "MENU_JSON", "REACT_ROUTES");

    /** {kind: JSP_LINKS / MENU_JSON / REACT_ROUTES, files: [glob], urlAttr, idPrefix} (design 6.5). */
    static Map<String, Object> extractRule(Object raw) {
        Object v = raw;
        if (v instanceof String text && !text.isBlank()) {
            try {
                v = JsonUtil.toMap(text);
            } catch (RuntimeException e) {
                throw bad("추출 규칙은 JSON 객체여야 합니다");
            }
        }
        if (!(v instanceof Map<?, ?> m)) {
            throw bad("화면 소스 추출은 추출 규칙이 필요합니다 (예: {\"kind\":\"JSP_LINKS\",\"files\":[\"**/layout/Left*.jsp\"]})");
        }
        Map<String, Object> out = new LinkedHashMap<>();
        String kind = m.get("kind") == null ? null : String.valueOf(m.get("kind")).strip();
        if (!EXTRACT_KINDS.contains(kind)) {
            throw bad("추출 규칙 kind는 " + String.join(", ", EXTRACT_KINDS) + " 중 하나입니다");
        }
        out.put("kind", kind);
        List<String> files = new ArrayList<>();
        if (m.get("files") instanceof List<?> l) {
            for (Object f : l) {
                String g = f == null ? "" : String.valueOf(f).strip();
                if (g.isEmpty() || g.length() > 300 || g.contains("..")) {
                    throw bad("추출 규칙 files는 소스 단위 기준 상대 경로 패턴입니다: " + g);
                }
                files.add(g);
            }
        } else if (m.get("files") instanceof String f && !f.isBlank()) {
            files.add(f.strip());
        }
        if (!"REACT_ROUTES".equals(kind) && files.isEmpty()) {
            throw bad("추출 규칙에 메뉴 파일 패턴(files)이 필요합니다 (예: **/layout/Left*.jsp)");
        }
        if (files.size() > 20) {
            throw bad("추출 규칙 files는 20개 이내입니다");
        }
        out.put("files", files);
        Object attr = m.get("urlAttr");
        out.put("urlAttr", attr == null || String.valueOf(attr).isBlank() ? "href" : Texts.cut(String.valueOf(attr).strip(), 40));
        Object level = m.get("levelBy");
        out.put("levelBy", level == null ? "UL_NESTING" : Texts.cut(String.valueOf(level).strip(), 30));
        return out;
    }

    private Map<String, Object> view(Map<String, Object> r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("sourceType", str(r, "SOURCE_TYPE"));
        m.put("envId", num(r, "ENV_ID"));
        m.put("queryText", str(r, "QUERY_TEXT"));
        m.put("fileSourceId", num(r, "FILE_SOURCE_ID"));
        m.put("filePattern", str(r, "FILE_PATTERN"));
        m.put("fileName", str(r, "FILE_NAME"));
        m.put("storePath", str(r, "STORE_PATH"));
        String cm = str(r, "COLUMN_MAP_TEXT");
        m.put("columnMap", cm == null ? null : JsonUtil.toMap(cm));
        String ml = str(r, "LABELS_TEXT");
        m.put("menuTypeLabels", ml == null ? List.of() : JsonUtil.toList(ml));
        m.put("orderRule", str(r, "ORDER_RULE"));
        m.put("leafOnlyYn", str(r, "LEAF_ONLY_YN"));
        String xr = str(r, "EXTRACT_RULE_TEXT");
        m.put("extractRule", xr == null ? null : JsonUtil.toMap(xr));
        m.put("dbUrl", str(r, "DB_URL"));
        m.put("dbUsername", str(r, "DB_USERNAME"));
        m.put("lastLoadedAt", r.get("LAST_LOADED_AT") == null ? null : r.get("LAST_LOADED_AT").toString());
        m.put("lastLoadedRows", num(r, "LAST_LOADED_ROWS"));
        m.put("lastLoadedBy", str(r, "LAST_LOADED_BY"));
        m.put("updatedBy", str(r, "MOD_ID") != null ? str(r, "MOD_ID") : str(r, "REG_ID"));
        return m;
    }

    /** The DB a DB_QUERY menu source reads: its own account when a JDBC URL is set, else the environment / global DB. */
    TargetSqlService.Target dbTarget(String code, Settings s) {
        if (s.dbUrl() == null) {
            return targetSql.target(code, s.envId());
        }
        String pw = s.dbPassword() != null ? s.dbPassword() : secrets.value(code, SystemSecretService.MENU_DB_PASSWORD);
        if (pw == null) {
            throw bad("DB 비밀번호를 입력하세요 (저장된 비밀번호가 없습니다)");
        }
        return TargetSqlService.Target.direct(s.dbUrl(), s.dbUsername(), pw);
    }

    /** Connection check with the saved settings overlaid by the unsaved form values (password typed or stored). */
    public Map<String, Object> testConnection(String code, Map<String, Object> body, String user) {
        requireSystem(code);
        SysValues.requireUser(user);
        Map<String, Object> b = new LinkedHashMap<>(body == null ? Map.of() : body);
        b.put("sourceType", "DB_QUERY");
        if (b.get("queryText") == null || String.valueOf(b.get("queryText")).isBlank()) {
            b.put("queryText", "SELECT 1 FROM DUAL");
        }
        Settings s = settings(code, b, row(code));
        return targetSql.testConnection(dbTarget(code, s));
    }

    private Map<String, Object> row(String code) {
        return first(jdbc.queryForList("SELECT M.*, JSON_SERIALIZE(M.COLUMN_MAP_JSON RETURNING CLOB) AS COLUMN_MAP_TEXT, "
                + "JSON_SERIALIZE(M.MENU_TYPE_LABELS RETURNING CLOB) AS LABELS_TEXT, JSON_SERIALIZE(M.EXTRACT_RULE_JSON RETURNING CLOB) AS EXTRACT_RULE_TEXT "
                + "FROM TB_SYS_MENU_SOURCE M WHERE M.SYSTEM_CODE = :c",
                new MapSqlParameterSource("c", code)));
    }

    /**
     * Menus as a tree walk: each top menu followed by its children (and theirs), siblings by sort order then source
     * row. Menus whose parent is missing are walked as tops; any left over (cycles) come last in source order.
     */
    static List<MenuFact> treeOrder(List<MenuFact> menus) {
        Set<String> ids = new HashSet<>();
        for (MenuFact m : menus) {
            if (m.getMenuId() != null) {
                ids.add(m.getMenuId());
            }
        }
        Map<String, List<MenuFact>> children = new LinkedHashMap<>();
        List<MenuFact> tops = new ArrayList<>();
        for (MenuFact m : menus) {
            String p = m.getParentMenuId();
            if (p == null || p.isBlank() || !ids.contains(p) || p.equals(m.getMenuId())) {
                tops.add(m);
            } else {
                children.computeIfAbsent(p, k -> new ArrayList<>()).add(m);
            }
        }
        Comparator<MenuFact> bySort = Comparator
                .comparing(MenuFact::getSortOrder, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(MenuFact::getSourceRowNo, Comparator.nullsLast(Comparator.naturalOrder()));
        tops.sort(Comparator.comparingInt(MenuFact::getMenuLevel).thenComparing(bySort));
        children.values().forEach(c -> c.sort(bySort));
        List<MenuFact> out = new ArrayList<>(menus.size());
        Set<MenuFact> seen = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        java.util.ArrayDeque<MenuFact> stack = new java.util.ArrayDeque<>();
        for (MenuFact top : tops) {
            stack.push(top);
            while (!stack.isEmpty()) {
                MenuFact m = stack.pop();
                if (!seen.add(m)) {
                    continue;
                }
                out.add(m);
                List<MenuFact> c = children.get(m.getMenuId());
                if (c != null) {
                    for (int i = c.size() - 1; i >= 0; i--) {
                        stack.push(c.get(i));
                    }
                }
            }
        }
        for (MenuFact m : menus) {
            if (seen.add(m)) {
                out.add(m);
            }
        }
        return out;
    }

    private static Map<String, Object> menuView(MenuFact m) {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("sourceRowNo", m.getSourceRowNo());
        p.put("menuId", m.getMenuId());
        p.put("parentMenuId", m.getParentMenuId());
        p.put("menuLevel", m.getMenuLevel());
        p.put("menuName", m.getMenuName());
        p.put("entryUrl", m.getEntryUrl());
        p.put("sortOrder", m.getSortOrder());
        p.put("menuType", m.getMenuType());
        p.put("use", m.isUse());
        p.put("sourceRef", m.getSourceRef());
        return p;
    }

    private Path storeFile(String code) {
        return Path.of(props.getWorkspaceDir(), "menus", code + ".csv");
    }

    /** Text of an uploaded or stored file: UTF-8 (BOM allowed), else the system / source charset. */
    private String decode(byte[] bytes, String code) {
        return CharsetDetector.decode(bytes, charset(code, null)).text().replace("﻿", "");
    }

    private Charset charset(String code, String sourceCharset) {
        String name = sourceCharset;
        if (name == null) {
            List<String> cs = jdbc.queryForList("SELECT SOURCE_CHARSET FROM TB_SYS_SYSTEM WHERE SYSTEM_CODE = :c AND SOURCE_CHARSET IS NOT NULL",
                    new MapSqlParameterSource("c", code), String.class);
            name = cs.isEmpty() ? props.getCharsetFallback() : cs.get(0);
        }
        try {
            return Charset.forName(name);
        } catch (RuntimeException e) {
            return StandardCharsets.UTF_8;
        }
    }

    private void requireSystem(String code) {
        SysValues.requireCode(code);
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM TB_SYS_SYSTEM WHERE SYSTEM_CODE = :c", new MapSqlParameterSource("c", code),
                Integer.class);
        if (n == null || n == 0) {
            throw new AnalyzerException(ErrorCode.API_004, "시스템이 없습니다: " + code);
        }
    }

    private static Map<String, Object> first(List<Map<String, Object>> rows) {
        return rows.isEmpty() ? null : rows.get(0);
    }
}
