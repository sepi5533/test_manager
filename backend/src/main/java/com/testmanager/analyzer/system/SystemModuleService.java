package com.testmanager.analyzer.system;

import static com.testmanager.analyzer.system.SysValues.bad;
import static com.testmanager.analyzer.system.SysValues.notFound;
import static com.testmanager.analyzer.system.SysValues.num;
import static com.testmanager.analyzer.system.SysValues.str;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.testmanager.analyzer.common.JsonUtil;

/**
 * Business modules of a system (system_info_manager 4.2 TB_SYS_MODULE): URL prefix, Java package and screen folder of
 * one business unit. The in-scope modules are the system's analysis / test scope (SCOPE_JSON), kept in step here.
 */
@Service
public class SystemModuleService {

    static final Pattern MODULE_CODE = Pattern.compile("^[A-Za-z0-9_-]{1,30}$");

    private final NamedParameterJdbcTemplate jdbc;
    private final SystemSourceService sources;

    public SystemModuleService(DataSource dataSource, SystemSourceService sources) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.sources = sources;
    }

    /**
     * Module candidates from the sub folders of one source folder (module tab "폴더에서 가져오기"): each sub folder is a
     * module, its package is the folder's path under src/main/java (or the nearest java / src folder), its URL prefix
     * the most used first URL segment of its controllers when that tells it from the other modules
     * ({@link #keepDistinctPrefixes}), and its view folder a folder of the same
     * name in the system's FRONTEND / FULL source units. "outside" lists the folders beside the chosen one that hold
     * controllers, batch jobs or listeners, as recommended shared modules.
     */
    public Map<String, Object> scan(String code, String path) {
        requireSystem(code);
        java.nio.file.Path dir = sources.checkLocalPath(path);
        if (!java.nio.file.Files.isDirectory(dir)) {
            throw bad("폴더가 아닙니다: " + path);
        }
        Set<String> viewDirs = new HashSet<>();
        for (String root : jdbc.queryForList("SELECT LOCAL_PATH FROM TB_SYS_SOURCE WHERE SYSTEM_CODE = :c AND USE_YN = 'Y' "
                + "AND SOURCE_ROLE IN ('FRONTEND', 'FULL') AND LOCAL_PATH IS NOT NULL", new MapSqlParameterSource("c", code), String.class)) {
            viewDirs.addAll(dirNames(java.nio.file.Path.of(root), 6));
        }
        Set<String> existing = new HashSet<>();
        List<Map<String, Object>> saved = list(code);
        for (Map<String, Object> m : saved) {
            existing.add(lower(m.get("moduleCode")));
            if (m.get("packagePrefix") != null) {
                existing.add(lower(m.get("packagePrefix")));
            }
        }
        Map<String, String> bizRules = bizRules(code);
        String pkgRoot = packageOf(dir);
        List<Map<String, Object>> out = new ArrayList<>();
        List<java.nio.file.Path> subs;
        try (var s = java.nio.file.Files.list(dir)) {
            subs = s.filter(java.nio.file.Files::isDirectory).filter(p -> !skipDir(p.getFileName().toString())).sorted().toList();
        } catch (java.io.IOException e) {
            throw bad("폴더를 읽을 수 없습니다: " + e.getMessage());
        }
        for (java.nio.file.Path sub : subs) {
            out.add(folderModule(sub, pkgRoot, viewDirs, bizRules, existing));
        }
        // folders beside the chosen one whose code starts flows too (common, login ...): recommended as shared modules
        List<Map<String, Object>> outside = new ArrayList<>();
        Set<String> codes = new HashSet<>();
        out.forEach(m -> codes.add(lower(m.get("moduleCode"))));
        for (java.nio.file.Path p : outsideFolders(dir)) {
            try {
                sources.checkLocalPath(p.toString());
            } catch (com.testmanager.analyzer.common.AnalyzerException e) {
                continue; // outside the allowed source roots
            }
            Map<String, Object> m = folderModule(p, packageOf(p.getParent()), viewDirs, bizRules, existing);
            if ((Integer) m.get("entryFiles") == 0) {
                continue; // only called from the business flows, no module of its own needed
            }
            if (!codes.add(lower(m.get("moduleCode")))) {
                String longer = p.getParent().getFileName() + "_" + p.getFileName();
                m.put("moduleCode", longer);
                m.put("validCode", MODULE_CODE.matcher(longer).matches() && codes.add(lower(longer)));
            }
            outside.add(m);
        }
        List<Map<String, Object>> all = new ArrayList<>(out);
        all.addAll(outside);
        keepDistinctPrefixes(all, saved);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("path", dir.toString());
        r.put("packageRoot", pkgRoot);
        r.put("modules", out);
        r.put("outside", outside);
        return r;
    }

    /** One folder as a module candidate; parentPkg is the package of its parent folder. */
    private static Map<String, Object> folderModule(java.nio.file.Path sub, String parentPkg, Set<String> viewDirs,
                                                    Map<String, String> bizRules, Set<String> existing) {
        String name = sub.getFileName().toString();
        int[] javaFiles = {0};
        int[] mappings = {0};
        int[] entryFiles = {0};
        Map<String, Integer> segs = new HashMap<>();
        try (var w = java.nio.file.Files.walk(sub)) {
            w.filter(p -> p.toString().endsWith(".java") && java.nio.file.Files.isRegularFile(p)).forEach(p -> {
                javaFiles[0]++;
                String text;
                try {
                    text = new String(java.nio.file.Files.readAllBytes(p), java.nio.charset.StandardCharsets.ISO_8859_1);
                } catch (java.io.IOException e) {
                    return;
                }
                entryFiles[0] += ENTRY_FILE.matcher(text).find() ? 1 : 0;
                mappings[0] += (int) MAPPING.matcher(text).results().count();
                urlSegments(text).forEach(seg -> segs.merge(seg, 1, Integer::sum));
            });
        } catch (java.io.IOException | java.io.UncheckedIOException e) {
            // unreadable sub folder: listed with what was counted
        }
        Map<String, Object> m = new LinkedHashMap<>();
        boolean validCode = MODULE_CODE.matcher(name).matches();
        m.put("moduleCode", name);
        m.put("moduleName", name);
        m.put("urlPrefix", urlPrefix(name, segs));
        m.put("packagePrefix", parentPkg.isEmpty() ? name : parentPkg + "." + name);
        m.put("viewFolder", viewDirs.contains(name.toLowerCase(Locale.ROOT)) ? name + "/" : null);
        m.put("bizCode", bizFor(name, bizRules));
        m.put("javaFiles", javaFiles[0]);
        m.put("mappings", mappings[0]);
        m.put("entryFiles", entryFiles[0]);
        m.put("exists", existing.contains(name.toLowerCase(Locale.ROOT)) || existing.contains(lower(m.get("packagePrefix"))));
        m.put("validCode", validCode);
        return m;
    }

    /**
     * Package folders outside dir: the siblings of dir and of each package folder above it, up to the java / src root.
     * Empty when dir is not under such a root.
     */
    static List<java.nio.file.Path> outsideFolders(java.nio.file.Path dir) {
        String pkg = packageOf(dir);
        List<java.nio.file.Path> out = new ArrayList<>();
        java.nio.file.Path at = dir;
        for (int i = pkg.isEmpty() ? 0 : pkg.split("\\.").length; i > 0; i--) {
            java.nio.file.Path self = at;
            at = at.getParent();
            try (var s = java.nio.file.Files.list(at)) {
                s.filter(java.nio.file.Files::isDirectory).filter(p -> !p.equals(self) && !skipDir(p.getFileName().toString()))
                        .sorted().forEach(out::add);
            } catch (java.io.IOException e) {
                break;
            }
        }
        return out;
    }

    /** A Java file whose code starts flows, by the standard signs EntryPointDetector uses. */
    static final Pattern ENTRY_FILE = Pattern.compile("(?m)^\\s*@(?:RestController|Controller|Scheduled|KafkaListener|RabbitListener|JmsListener)\\b"
            + "|\\bextends\\s+QuartzJobBean\\b|\\bimplements\\s[^{;]*\\bJob\\b");

    private static final Pattern MAPPING = Pattern.compile(
            "@(?:Request|Get|Post|Put|Delete|Patch)Mapping\\s*\\(\\s*(?:value\\s*=\\s*|path\\s*=\\s*)?\\{?\\s*\"([^\"]*)\"");
    /** @RequestMapping of a class: its arguments, then other annotations, comments and modifiers up to the class keyword. */
    private static final Pattern CLASS_MAPPING = Pattern.compile("@RequestMapping\\s*\\((?:[^()\"]|\"[^\"]*\")*+\\)\\s*"
            + "(?:@[\\w.]++\\s*(?:\\((?:[^()\"]|\"[^\"]*\")*+\\)\\s*)?|(?:public|final|abstract)\\s+"
            + "|/\\*(?:[^*]|\\*(?!/))*+\\*/\\s*|//[^\n]*+\\s*)*+class\\b");
    /** First segments every module of an API server shares. */
    private static final Pattern GENERIC_SEGMENT = Pattern.compile("(?i)api|rest|v\\d+");
    private static final Set<String> SKIP_DIRS = Set.of("node_modules", "target", "build", "bin", "out", "dist", "work", "logs",
            "tmp", "temp", "localenv", "deploy", "backup", "bak", "old", "copy", "meta-inf");

    static boolean skipDir(String name) {
        return name.startsWith(".") || SKIP_DIRS.contains(name.toLowerCase(Locale.ROOT));
    }

    /**
     * First URL segments of a Java file. With a class-level mapping only that one counts: the method values are
     * relative to it ("/search" under "/api/v1/x" is no first segment). A class mapping given as a constant gives none.
     */
    static List<String> urlSegments(String source) {
        var c = CLASS_MAPPING.matcher(source);
        List<String> out = new ArrayList<>();
        boolean onClass = false;
        while (c.find()) {
            onClass = true;
            var m = MAPPING.matcher(c.group());
            if (m.find()) {
                out.add(firstSegment(m.group(1)));
            }
        }
        if (!onClass) {
            MAPPING.matcher(source).results().forEach(m -> out.add(firstSegment(m.group(1))));
        }
        out.removeIf(java.util.Objects::isNull);
        return out;
    }

    /**
     * Clears the URL prefix of the candidates it does not tell apart: a generic one (/api/, /v1/) or one another
     * candidate or saved module has too. Otherwise the entry points without a matching package would all fall into the
     * first module with that prefix ({@link ModuleScopeService#moduleOf}). The module named like the prefix keeps it.
     */
    static void keepDistinctPrefixes(List<Map<String, Object>> candidates, List<Map<String, Object>> saved) {
        Map<String, Set<String>> owners = new HashMap<>();
        for (List<Map<String, Object>> l : List.of(candidates, saved)) {
            for (Map<String, Object> m : l) {
                if (m.get("urlPrefix") != null) {
                    owners.computeIfAbsent(lower(m.get("urlPrefix")), k -> new HashSet<>()).add(lower(m.get("moduleCode")));
                }
            }
        }
        for (Map<String, Object> m : candidates) {
            if (m.get("urlPrefix") == null) {
                continue;
            }
            String prefix = lower(m.get("urlPrefix"));
            boolean ownName = prefix.equals("/" + lower(m.get("moduleCode")) + "/");
            if (!ownName && (owners.get(prefix).size() > 1 || GENERIC_SEGMENT.matcher(prefix.replace("/", "")).matches())) {
                m.put("urlPrefix", null);
            }
        }
    }

    private static String lower(Object o) {
        return String.valueOf(o).toLowerCase(Locale.ROOT);
    }

    /** URL prefix of a scanned module: its own name when used at least as often as any other first segment. */
    static String urlPrefix(String module, Map<String, Integer> segs) {
        String top = segs.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
        if (top == null) {
            return null;
        }
        return "/" + (segs.getOrDefault(module, 0) >= segs.get(top) ? module : top) + "/";
    }

    /** Java package of a folder: its path below the last "java" segment (else below "src"), dotted. */
    static String packageOf(java.nio.file.Path dir) {
        List<String> segs = new ArrayList<>();
        dir.forEach(p -> segs.add(p.toString()));
        int at = -1;
        for (int i = segs.size() - 1; i >= 0 && at < 0; i--) {
            if (segs.get(i).equalsIgnoreCase("java")) {
                at = i;
            }
        }
        for (int i = segs.size() - 1; i >= 0 && at < 0; i--) {
            if (segs.get(i).equalsIgnoreCase("src")) {
                at = i;
            }
        }
        if (at < 0) {
            return "";
        }
        List<String> rest = segs.subList(at + 1, segs.size());
        return rest.stream().allMatch(s -> s.matches("[A-Za-z_$][A-Za-z0-9_$]*")) ? String.join(".", rest) : "";
    }

    /** Lower-case names of the folders under root, to the given depth, build / copy folders left out. */
    private static Set<String> dirNames(java.nio.file.Path root, int depth) {
        Set<String> out = new HashSet<>();
        if (!java.nio.file.Files.isDirectory(root)) {
            return out;
        }
        try {
            java.nio.file.Files.walkFileTree(root, Set.of(), depth, new java.nio.file.SimpleFileVisitor<>() {
                @Override
                public java.nio.file.FileVisitResult preVisitDirectory(java.nio.file.Path d, java.nio.file.attribute.BasicFileAttributes a) {
                    if (!d.equals(root) && skipDir(d.getFileName().toString())) {
                        return java.nio.file.FileVisitResult.SKIP_SUBTREE;
                    }
                    if (!d.equals(root)) {
                        out.add(d.getFileName().toString().toLowerCase(Locale.ROOT));
                    }
                    return java.nio.file.FileVisitResult.CONTINUE;
                }

                @Override
                public java.nio.file.FileVisitResult visitFileFailed(java.nio.file.Path f, java.io.IOException e) {
                    return java.nio.file.FileVisitResult.CONTINUE;
                }
            });
        } catch (java.io.IOException e) {
            // partial result is fine
        }
        return out;
    }

    private Map<String, String> bizRules(String code) {
        Map<String, String> bizRules = new LinkedHashMap<>();
        for (Map<String, Object> r : jdbc.queryForList("SELECT BIZ_CODE, MATCH_VALUE FROM TB_TEST_BIZ_CODE WHERE PROJECT_CODE = :c "
                + "AND USE_YN = 'Y' ORDER BY PRIORITY", new MapSqlParameterSource("c", code))) {
            bizRules.putIfAbsent(String.valueOf(r.get("MATCH_VALUE")).toLowerCase(Locale.ROOT), str(r, "BIZ_CODE"));
        }
        return bizRules;
    }

    static String bizFor(String mod, Map<String, String> bizRules) {
        for (var e : bizRules.entrySet()) {
            String match = e.getKey();
            if (match.contains("/" + mod + "/") || match.contains("." + mod + ".") || match.equals(mod) || match.endsWith("." + mod)) {
                return e.getValue();
            }
        }
        return null;
    }

    public List<Map<String, Object>> list(String code) {
        requireSystem(code);
        return jdbc.queryForList("SELECT * FROM TB_SYS_MODULE WHERE SYSTEM_CODE = :c ORDER BY SORT_NO, MODULE_CODE",
                new MapSqlParameterSource("c", code)).stream().map(SystemModuleService::view).toList();
    }

    /** Replaces the module list of the system (bulk save of the module tab) and re-derives SCOPE_JSON. */
    @Transactional
    @SuppressWarnings("unchecked")
    public Map<String, Object> save(String code, Map<String, Object> body, String user) {
        String u = SysValues.requireUser(user);
        requireSystem(code);
        Object items = body.get("modules");
        if (!(items instanceof List<?> l)) {
            throw bad("modules 배열이 필요합니다");
        }
        List<Map<String, Object>> rows = values((List<Map<String, Object>>) l);
        MapSqlParameterSource c = new MapSqlParameterSource("c", code).addValue("u", u);
        // keep who first registered a module that stays
        Map<String, Map<String, Object>> before = new HashMap<>();
        for (Map<String, Object> r : jdbc.queryForList("SELECT MODULE_CODE, REG_ID, REG_DT FROM TB_SYS_MODULE WHERE SYSTEM_CODE = :c", c)) {
            before.put(str(r, "MODULE_CODE"), r);
        }
        jdbc.update("DELETE FROM TB_SYS_MODULE WHERE SYSTEM_CODE = :c", c);
        for (Map<String, Object> v : rows) {
            Map<String, Object> old = before.get((String) v.get("moduleCode"));
            java.sql.Timestamp now = new java.sql.Timestamp(System.currentTimeMillis());
            MapSqlParameterSource p = new MapSqlParameterSource(v).addValue("c", code)
                    .addValue("regId", old == null ? u : old.get("REG_ID"))
                    .addValue("regDt", old == null ? now : old.get("REG_DT"), java.sql.Types.TIMESTAMP)
                    .addValue("modId", old == null ? null : u, java.sql.Types.VARCHAR)
                    .addValue("modDt", old == null ? null : now, java.sql.Types.TIMESTAMP);
            jdbc.update("INSERT INTO TB_SYS_MODULE (SYSTEM_CODE, MODULE_CODE, MODULE_NAME, URL_PREFIX, PACKAGE_PREFIX, VIEW_FOLDER, BIZ_CODE, "
                    + "IN_SCOPE_YN, SORT_NO, REG_ID, REG_DT, MOD_ID, MOD_DT) VALUES (:c, :moduleCode, :moduleName, :urlPrefix, :packagePrefix, "
                    + ":viewFolder, :bizCode, :inScopeYn, :sortNo, :regId, :regDt, :modId, :modDt)", p);
        }
        String scope = scopeJson(rows);
        jdbc.update("UPDATE TB_SYS_SYSTEM SET SCOPE_JSON = :s, MOD_ID = :u, MOD_DT = SYSTIMESTAMP WHERE SYSTEM_CODE = :c",
                c.addValue("s", scope));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("modules", list(code));
        out.put("scope", scope == null ? null : JsonUtil.toMap(scope));
        return out;
    }

    /**
     * Module candidates from a RUN's entry points (design 4.4 /modules/suggest): the package segment after the common
     * package root is the module, its most used first URL segment the URL prefix, and a screen folder of the same name
     * (from the system's frontend RUNs) the view folder. Existing modules are marked, not replaced.
     */
    public Map<String, Object> suggest(String code, long runId) {
        requireSystem(code);
        List<Map<String, Object>> run = jdbc.queryForList("SELECT PROJECT_CODE, SOURCE_KIND, STATUS FROM TB_ANALYSIS_RUN WHERE RUN_ID = :id",
                new MapSqlParameterSource("id", runId));
        if (run.isEmpty()) {
            throw notFound("RUN #" + runId + "을(를) 찾을 수 없습니다");
        }
        if (!code.equals(str(run.get(0), "PROJECT_CODE"))) {
            throw bad("RUN #" + runId + "은(는) 다른 시스템의 RUN입니다");
        }
        if ("FRONTEND".equals(str(run.get(0), "SOURCE_KIND"))) {
            throw bad("화면 RUN에는 진입점이 없습니다. 백엔드(BACKEND·FULL) RUN을 고르세요");
        }
        List<String[]> entries = jdbc.query("SELECT URL_PATH, CLASS_FQN FROM TB_SRC_METHOD WHERE RUN_ID = :id AND ENTRY_TYPE IS NOT NULL",
                new MapSqlParameterSource("id", runId), (rs, i) -> new String[] {rs.getString(1), rs.getString(2)});
        Set<String> folders = new HashSet<>(jdbc.queryForList("SELECT DISTINCT REGEXP_SUBSTR(F.FOLDER_PATH, '[^/]+', 1, 1) FROM TB_FE_SCREEN F "
                        + "JOIN TB_ANALYSIS_RUN R ON R.RUN_ID = F.RUN_ID WHERE R.PROJECT_CODE = :c AND R.STATUS = 'COMPLETED' "
                        + "AND (R.RUN_ID = :id OR R.LINKED_RUN_ID = :id) AND F.FOLDER_PATH IS NOT NULL",
                new MapSqlParameterSource("c", code).addValue("id", runId), String.class));
        Map<String, String> bizRules = new LinkedHashMap<>();
        for (Map<String, Object> r : jdbc.queryForList("SELECT BIZ_CODE, MATCH_VALUE FROM TB_TEST_BIZ_CODE WHERE PROJECT_CODE = :c "
                + "AND USE_YN = 'Y' ORDER BY PRIORITY", new MapSqlParameterSource("c", code))) {
            bizRules.putIfAbsent(String.valueOf(r.get("MATCH_VALUE")).toLowerCase(Locale.ROOT), str(r, "BIZ_CODE"));
        }
        Set<String> existing = new HashSet<>();
        List<Map<String, Object>> saved = list(code);
        saved.forEach(m -> existing.add((String) m.get("moduleCode")));
        List<Map<String, Object>> candidates = suggestModules(entries, folders);
        keepDistinctPrefixes(candidates, saved);
        for (Map<String, Object> m : candidates) {
            m.put("exists", existing.contains(m.get("moduleCode")));
            String mod = (String) m.get("moduleCode");
            bizRules.forEach((match, biz) -> {
                if (m.get("bizCode") == null && (match.contains("/" + mod + "/") || match.contains("." + mod + ".")
                        || match.equals(mod) || match.endsWith("." + mod))) {
                    m.put("bizCode", biz);
                }
            });
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("runId", runId);
        out.put("entryPoints", entries.size());
        out.put("packageRoot", packageRoot(entries.stream().map(e -> pkg(e[1])).toList()));
        out.put("modules", candidates);
        return out;
    }

    // ------------------------------------------------------------ pure logic (unit tested)

    /** Validated rows of the bulk save; codes must be unique. */
    static List<Map<String, Object>> values(List<Map<String, Object>> items) {
        List<Map<String, Object>> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int sort = 1;
        for (Map<String, Object> item : items) {
            if (item == null) {
                continue;
            }
            Map<String, Object> v = new LinkedHashMap<>();
            String mc = SysValues.required(item, "moduleCode", 30, "모듈 코드");
            if (!MODULE_CODE.matcher(mc).matches()) {
                throw bad("모듈 코드는 영문·숫자·_ - 30자 이내입니다: " + mc);
            }
            if (!seen.add(mc.toLowerCase(Locale.ROOT))) {
                throw bad("모듈 코드가 중복됩니다: " + mc);
            }
            v.put("moduleCode", mc);
            v.put("moduleName", SysValues.required(item, "moduleName", 200, "모듈명(" + mc + ")"));
            String url = SysValues.text(item, "urlPrefix", 200, "URL 접두어");
            if (url != null) {
                url = (url.startsWith("/") ? "" : "/") + url;
                url = url.endsWith("/") ? url : url + "/";
            }
            v.put("urlPrefix", url);
            v.put("packagePrefix", SysValues.text(item, "packagePrefix", 300, "패키지 접두어"));
            String folder = SysValues.text(item, "viewFolder", 300, "화면 폴더");
            if (folder != null) {
                folder = folder.replace('\\', '/').replaceAll("^/+", "");
                folder = folder.endsWith("/") ? folder : folder + "/";
            }
            v.put("viewFolder", folder);
            String biz = SysValues.text(item, "bizCode", 10, "업무 코드");
            v.put("bizCode", biz == null ? null : biz.toUpperCase(Locale.ROOT));
            v.put("inScopeYn", SysValues.yn(item, "inScopeYn", SysValues.yn(item, "inScope", "Y")));
            Long s = SysValues.id(item, "sortNo");
            v.put("sortNo", s == null ? sort : s);
            sort++;
            out.add(v);
        }
        return out;
    }

    /**
     * SCOPE_JSON of the system: null (= whole system) when every module is in scope or there are none, otherwise the
     * in-scope module codes and their URL prefixes.
     */
    static String scopeJson(List<Map<String, Object>> modules) {
        List<Map<String, Object>> in = modules.stream().filter(m -> "Y".equals(m.get("inScopeYn"))).toList();
        if (modules.isEmpty() || in.size() == modules.size()) {
            return null;
        }
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("modules", in.stream().map(m -> m.get("moduleCode")).toList());
        s.put("urlPrefixes", in.stream().map(m -> m.get("urlPrefix")).filter(java.util.Objects::nonNull).toList());
        return JsonUtil.toJson(s);
    }

    /** Candidates from [urlPath (comma separated), classFqn] entry rows and first-level screen folders. */
    static List<Map<String, Object>> suggestModules(List<String[]> entries, Set<String> screenFolders) {
        String root = packageRoot(entries.stream().map(e -> pkg(e[1])).toList());
        Map<String, Map<String, Integer>> urlCounts = new TreeMap<>();
        Map<String, Integer> entryCounts = new HashMap<>();
        for (String[] e : entries) {
            String p = pkg(e[1]);
            // entry points outside the root (outliers) are left out of the suggestion
            String rest = root.isEmpty() ? p : p.startsWith(root + ".") ? p.substring(root.length() + 1) : "";
            String module = rest.isEmpty() ? null : rest.split("\\.")[0];
            if (module == null || !MODULE_CODE.matcher(module).matches()) {
                continue;
            }
            entryCounts.merge(module, 1, Integer::sum);
            Map<String, Integer> urls = urlCounts.computeIfAbsent(module, k -> new HashMap<>());
            if (e[0] != null) {
                for (String u : e[0].split(",")) {
                    String seg = firstSegment(u);
                    if (seg != null) {
                        urls.merge(seg, 1, Integer::sum);
                    }
                }
            }
        }
        Set<String> folders = new HashSet<>();
        screenFolders.stream().filter(java.util.Objects::nonNull).forEach(f -> folders.add(f.toLowerCase(Locale.ROOT)));
        List<Map<String, Object>> out = new ArrayList<>();
        for (var en : urlCounts.entrySet()) {
            String module = en.getKey();
            String seg = en.getValue().entrySet().stream().max(Map.Entry.<String, Integer>comparingByValue()
                    .thenComparing(x -> x.getKey().equals(module) ? 1 : 0)).map(Map.Entry::getKey).orElse(null);
            // the module's own name wins when it is used at least as often as any other first segment
            if (seg != null && en.getValue().getOrDefault(module, 0) >= en.getValue().get(seg)) {
                seg = module;
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("moduleCode", module);
            m.put("moduleName", module);
            m.put("urlPrefix", seg == null ? null : "/" + seg + "/");
            m.put("packagePrefix", root.isEmpty() ? module : root + "." + module);
            m.put("viewFolder", folders.contains(module.toLowerCase(Locale.ROOT)) ? module + "/" : null);
            m.put("bizCode", null);
            m.put("entryPoints", entryCounts.getOrDefault(module, 0));
            m.put("urlSegments", en.getValue());
            out.add(m);
        }
        out.sort(Comparator.comparing((Map<String, Object> m) -> -((Integer) m.get("entryPoints"))).thenComparing(m -> (String) m.get("moduleCode")));
        return out;
    }

    /** Longest common package prefix (whole segments) of the entry classes. */
    /**
     * Package under which the modules sit: descends while one child package holds at least ROOT_SHARE of the entry
     * points (one per list element) and has deeper packages, so a few outliers (e.g. one controller in com.x.com
     * beside 4,683 in com.x.cpms) do not pull the root up to com.x.
     */
    static String packageRoot(List<String> packages) {
        List<String[]> ps = packages.stream().filter(p -> p != null && !p.isEmpty()).map(p -> p.split("\\.")).toList();
        if (ps.isEmpty()) {
            return "";
        }
        List<String> root = new ArrayList<>();
        while (true) {
            int depth = root.size();
            List<String[]> under = ps.stream().filter(s -> s.length > depth && startsWith(s, root)).toList();
            Map<String, Long> children = new HashMap<>();
            under.forEach(s -> children.merge(s[depth], 1L, Long::sum));
            var top = children.entrySet().stream().max(Map.Entry.comparingByValue()).orElse(null);
            if (top == null || top.getValue() < ROOT_SHARE * ps.size()) {
                break;
            }
            // the child must have deeper packages, otherwise it is itself the module
            boolean deeper = under.stream().anyMatch(s -> s[depth].equals(top.getKey()) && s.length > depth + 1);
            if (!deeper) {
                break;
            }
            root.add(top.getKey());
        }
        return String.join(".", root);
    }

    private static final double ROOT_SHARE = 0.9;

    private static boolean startsWith(String[] s, List<String> prefix) {
        for (int i = 0; i < prefix.size(); i++) {
            if (!s[i].equals(prefix.get(i))) {
                return false;
            }
        }
        return true;
    }

    static String pkg(String classFqn) {
        if (classFqn == null) {
            return "";
        }
        int dot = classFqn.lastIndexOf('.');
        return dot < 0 ? "" : classFqn.substring(0, dot);
    }

    static String firstSegment(String url) {
        if (url == null) {
            return null;
        }
        for (String s : url.strip().split("/")) {
            if (!s.isBlank()) {
                return s.contains(".") || s.contains("{") || s.contains("*") ? null : s;
            }
        }
        return null;
    }

    // ------------------------------------------------------------ helpers

    private void requireSystem(String code) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM TB_SYS_SYSTEM WHERE SYSTEM_CODE = :c", new MapSqlParameterSource("c", code), Integer.class);
        if (n == null || n == 0) {
            throw notFound("시스템을 찾을 수 없습니다: " + code);
        }
    }

    static Map<String, Object> view(Map<String, Object> r) {
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("moduleCode", r.get("MODULE_CODE"));
        v.put("moduleName", r.get("MODULE_NAME"));
        v.put("urlPrefix", r.get("URL_PREFIX"));
        v.put("packagePrefix", r.get("PACKAGE_PREFIX"));
        v.put("viewFolder", r.get("VIEW_FOLDER"));
        v.put("bizCode", r.get("BIZ_CODE"));
        v.put("inScopeYn", r.get("IN_SCOPE_YN"));
        v.put("sortNo", num(r, "SORT_NO"));
        return v;
    }
}
