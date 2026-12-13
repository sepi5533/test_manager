package com.testmanager.analyzer.system.probe;

import static com.testmanager.analyzer.system.SysValues.bad;
import static com.testmanager.analyzer.system.SysValues.notFound;
import static com.testmanager.analyzer.system.SysValues.num;
import static com.testmanager.analyzer.system.SysValues.str;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.system.SysValues;
import com.testmanager.analyzer.system.SystemModuleService;
import com.testmanager.analyzer.system.SystemSourceService;
import com.testmanager.analyzer.system.rule.AnalyzeRuleService;
import com.testmanager.analyzer.system.rule.EffectiveSettingsResolver;
import com.testmanager.analyzer.system.rule.SettingsTree;

import tools.jackson.databind.JsonNode;

/**
 * Settings probe (system_info_manager 6.6): scans the system's LOCAL source units (or a folder given by the person,
 * e.g. the repository root before units exist), turns what it sees into suggestions and keeps them in TB_SYS_PROBE.
 * Nothing changes until the person applies a suggestion; applying goes through the same services as the tabs
 * (source unit, analysis rule, system fields, modules), so history and validation stay the same.
 */
@Service
public class SystemProbeService {

    /** Suggestion targets. */
    static final String EXCLUDE = "EXCLUDE_DIRS";
    static final String RULE = "RULE";
    static final String SYSTEM = "SYSTEM";
    static final String MODULES = "MODULES";
    static final String INFO = "INFO";
    static final Set<String> SYSTEM_FIELDS = Set.of("SOURCE_CHARSET", "LANGUAGE_LEVEL", "FRAMEWORK");

    private final NamedParameterJdbcTemplate jdbc;
    private final AnalyzerProperties props;
    private final SystemSourceService sources;
    private final SystemModuleService modules;
    private final AnalyzeRuleService rules;
    private final EffectiveSettingsResolver resolver;

    public SystemProbeService(DataSource dataSource, AnalyzerProperties props, SystemSourceService sources, SystemModuleService modules,
                              AnalyzeRuleService rules, EffectiveSettingsResolver resolver) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.props = props;
        this.sources = sources;
        this.modules = modules;
        this.rules = rules;
        this.resolver = resolver;
    }

    // ------------------------------------------------------------ probe

    /** body {sourceId?, path?}: one unit, a folder, or (neither) every active LOCAL unit of the system. */
    public Map<String, Object> probe(String code, Map<String, Object> body, String user) {
        String u = SysValues.requireUser(user);
        Map<String, Object> sys = system(code);
        Long sourceId = SysValues.id(body, "sourceId");
        String path = SysValues.text(body, "path", 1000, "경로");
        List<Target> targets = new ArrayList<>();
        if (path != null) {
            targets.add(new Target(null, "경로 " + path, sources.checkLocalPath(path), List.of()));
        } else {
            List<Map<String, Object>> units = jdbc.queryForList("SELECT SOURCE_ID, SOURCE_NAME, LOCAL_PATH, EXCLUDE_DIRS FROM TB_SYS_SOURCE "
                    + "WHERE SYSTEM_CODE = :c AND USE_YN = 'Y' AND VCS_TYPE = 'LOCAL' AND LOCAL_PATH IS NOT NULL"
                    + (sourceId == null ? "" : " AND SOURCE_ID = :s") + " ORDER BY SORT_NO, SOURCE_ID",
                    new MapSqlParameterSource("c", code).addValue("s", sourceId));
            if (units.isEmpty()) {
                throw bad(sourceId == null ? "점검할 LOCAL 소스 단위가 없습니다. 경로를 직접 입력하세요" : "소스 단위 #" + sourceId + "은(는) LOCAL 경로가 없습니다");
            }
            for (Map<String, Object> r : units) {
                targets.add(new Target(num(r, "SOURCE_ID"), str(r, "SOURCE_NAME"), sources.checkLocalPath(str(r, "LOCAL_PATH")),
                        SysValues.list(str(r, "EXCLUDE_DIRS"))));
            }
        }
        List<Map<String, Object>> suggestions = new ArrayList<>();
        List<Map<String, Object>> scans = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Target t : targets) {
            if (!Files.isDirectory(t.root())) {
                throw bad("폴더가 없습니다: " + t.root());
            }
            EffectiveSettingsResolver.Effective eff = resolver.resolve(code, t.sourceId(), null);
            Set<String> excluded = new LinkedHashSet<>(props.getSource().getExcludeDirs());
            excluded.addAll(t.excludes());
            excluded.addAll(strings(eff.values().get("source.exclude-dirs")));
            ProbeScanner.Scan s;
            try {
                s = ProbeScanner.scan(t.root(), excluded);
            } catch (IOException e) {
                throw bad("폴더를 읽지 못했습니다: " + e.getMessage());
            }
            scans.add(scanView(t, s));
            for (Map<String, Object> sug : suggest(code, sys, t, s, eff, excluded)) {
                // the same suggestion from two units (e.g. charset) is shown once
                String key = sug.get("target") + "|" + sug.get("key") + "|" + JsonUtil.toJson(sug.get("value"));
                if (seen.add(key)) {
                    sug.put("id", "S" + (suggestions.size() + 1));
                    suggestions.add(sug);
                }
            }
        }
        suggestions.addAll(moduleSuggestions(code, sys, suggestions.size()));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("scans", scans);
        result.put("suggestions", suggestions);
        var keys = new org.springframework.jdbc.support.GeneratedKeyHolder();
        jdbc.update("INSERT INTO TB_SYS_PROBE (SYSTEM_CODE, SOURCE_ID, PROBED_BY, RESULT_JSON) VALUES (:c, :s, :u, JSON(:r))",
                new MapSqlParameterSource("c", code).addValue("s", path == null ? sourceId : null).addValue("u", u)
                        .addValue("r", JsonUtil.toJson(result)), keys, new String[] {"PROBE_ID"});
        return get(code, keys.getKey().longValue());
    }

    record Target(Long sourceId, String name, Path root, List<String> excludes) {
    }

    /** Suggestions from one scan; status NEW, COVERED (already so) or INFO (shown, nothing to apply). */
    List<Map<String, Object>> suggest(String code, Map<String, Object> sys, Target t, ProbeScanner.Scan s, EffectiveSettingsResolver.Effective eff,
                                      Set<String> excluded) {
        List<Map<String, Object>> out = new ArrayList<>();
        JsonNode values = eff.values();
        // 1. copies and build folders → exclude by folder name
        Map<String, List<String>> names = new LinkedHashMap<>();
        for (ProbeScanner.Copy c : s.copies()) {
            names.computeIfAbsent(excludeName(c.dir()), k -> new ArrayList<>())
                    .add(c.dir() + ": 파일 " + c.files() + "개 중 " + c.duplicates() + "개가 " + c.of() + "와 같은 경로 (복사본)");
        }
        for (ProbeScanner.Dir d : s.buildDirs()) {
            names.computeIfAbsent(last(d.path()), k -> new ArrayList<>()).add(d.path() + ": 빌드·배포용 이름의 폴더, 소스성 파일 " + d.sourceFiles() + "개");
        }
        Set<String> lowExcluded = new HashSet<>();
        excluded.forEach(e -> lowExcluded.add(e.toLowerCase(Locale.ROOT)));
        names.forEach((name, ev) -> {
            boolean covered = lowExcluded.contains(name.toLowerCase(Locale.ROOT));
            Map<String, Object> m = suggestion(EXCLUDE, t.sourceId() == null ? "source.exclude-dirs" : "EXCLUDE_DIRS",
                    "제외 폴더 추가: " + name, List.of(name), ev, covered ? "COVERED" : "NEW");
            m.put("sourceId", t.sourceId());
            m.put("note", "같은 이름의 폴더는 어디에 있든 제외됩니다" + (t.sourceId() == null ? " (소스 단위가 없어 시스템 규칙에 추가)" : ""));
            out.add(m);
        });
        // 2. web root, tiles, view resolver, URL suffix
        // web roots outside copies and build / server folders (a Tomcat under localenv has its own WEB-INF examples)
        List<String> roots = s.webRoots().stream().filter(w -> s.copies().stream().noneMatch(c -> (w + "/").startsWith(c.dir() + "/"))
                && s.buildDirs().stream().noneMatch(d -> (w + "/").startsWith(d.path() + "/"))).toList();
        if (!roots.isEmpty()) {
            String cur = textOf(values, "frontend.jsp.webapp-root");
            out.add(suggestion(roots.size() == 1 ? INFO : RULE, "frontend.jsp.webapp-root", "웹 루트: " + roots.get(0), roots.get(0),
                    List.of("WEB-INF가 있는 폴더: " + String.join(", ", roots), "웹 루트는 WEB-INF 자동 탐지가 우선합니다"),
                    roots.size() == 1 ? "INFO" : roots.get(0).equals(cur) ? "COVERED" : "NEW"));
        }
        if (!s.tilesFiles().isEmpty()) {
            out.add(suggestion(INFO, "tiles", "Tiles 정의 " + s.tilesFiles().size() + "개", null, s.tilesFiles().subList(0, Math.min(5,
                    s.tilesFiles().size())), "INFO"));
        }
        rule(out, values, "frontend.jsp.view-prefix", "뷰 prefix", s.viewPrefix(), "InternalResourceViewResolver prefix");
        rule(out, values, "frontend.jsp.view-suffix", "뷰 suffix", s.viewSuffix(), "InternalResourceViewResolver suffix");
        int mappings = s.urlSuffixes().values().stream().mapToInt(Integer::intValue).sum();
        s.urlSuffixes().entrySet().stream().max(Map.Entry.comparingByValue()).ifPresent(e -> {
            if (!"(없음)".equals(e.getKey()) && e.getValue() * 100 >= mappings * 60) {
                rule(out, values, "frontend.jsp.url-suffix", "URL 확장자", e.getKey(),
                        "매핑 " + mappings + "개 중 " + e.getValue() + "개가 " + e.getKey() + " " + s.urlSuffixes()
                                + (s.servletPatterns().isEmpty() ? "" : ", web.xml url-pattern " + s.servletPatterns()));
            }
        });
        // 3. charset, Java level, framework → system fields
        if (s.utf8Checked() >= 10) {
            int pct = s.utf8Failed() * 100 / s.utf8Checked();
            String enc = s.pageEncodings().entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
            // the system charset is the fallback for files that are not UTF-8: any real share of them decides it
            String charset = s.utf8Failed() * 100 >= s.utf8Checked() * 2 ? ("EUC-KR".equals(enc) ? "EUC-KR" : "MS949") : s.utf8Failed() == 0 ? "UTF-8" : null;
            if (charset != null) {
                out.add(systemField(sys, "SOURCE_CHARSET", "소스 문자셋", charset, "파일 " + s.utf8Checked() + "개 중 UTF-8로 읽히지 않는 파일 "
                        + s.utf8Failed() + "개 (" + pct + "%)" + (s.pageEncodings().isEmpty() ? "" : ", JSP pageEncoding " + s.pageEncodings())));
            }
        }
        if (s.javaLevel() != null) {
            out.add(systemField(sys, "LANGUAGE_LEVEL", "Java 버전", s.javaLevel(), s.javaEvidence()));
        }
        if (s.framework() != null) {
            out.add(systemField(sys, "FRAMEWORK", "프레임워크", s.framework(), s.frameworkEvidence()));
        }
        // 4. generic base controllers → view convention draft (edited in the rule tab: views cannot be guessed)
        Set<String> conventions = new HashSet<>();
        JsonNode vc = values.get("frontend.jsp.view-conventions");
        if (vc != null && vc.isArray()) {
            vc.forEach(n -> {
                JsonNode b = n.get("base-class") == null ? n.get("baseClass") : n.get("base-class");
                if (b != null) {
                    conventions.add(b.asString());
                }
            });
        }
        for (ProbeScanner.BaseController b : s.baseControllers().subList(0, Math.min(5, s.baseControllers().size()))) {
            Map<String, Object> draft = new LinkedHashMap<>();
            draft.put("base-class", b.name());
            if (b.method() != null) {
                draft.put("method", b.method());
            }
            draft.put("views", Map.of("LIST", "(직접 입력)"));
            Map<String, Object> m = suggestion(INFO, "frontend.jsp.view-conventions", "공통 컨트롤러 규칙: " + b.name(), draft,
                    List.of(b.file() + ": 이 클래스를 상속한 컨트롤러 " + b.children() + "개",
                            b.method() == null ? "자식이 부르는 String 메서드를 찾지 못했습니다" : "자식이 " + b.method() + "()를 " + b.methodCalls() + "번 호출"),
                    conventions.contains(b.name()) ? "COVERED" : "INFO");
            m.put("note", "뷰 이름 규칙(views)은 추정할 수 없어 분석 규칙 탭에서 초안을 고쳐 저장하세요");
            out.add(m);
        }
        // 5. menu source candidates
        List<String> menuEv = new ArrayList<>();
        s.menuTables().forEach((tbl, n) -> menuEv.add("Mapper XML에서 조회하는 메뉴 테이블 " + tbl + " (" + n + "곳) → DB 조회 방식"));
        s.menuScripts().forEach(f -> menuEv.add("메뉴 INSERT 스크립트 " + f + " → 파일 방식"));
        s.menuJsps().forEach(f -> menuEv.add("메뉴 JSP " + f + " → 화면 추출 방식(JSP 링크)"));
        if (!menuEv.isEmpty()) {
            Map<String, Object> ms = jdbc.queryForList("SELECT SOURCE_TYPE FROM TB_SYS_MENU_SOURCE WHERE SYSTEM_CODE = :c",
                    new MapSqlParameterSource("c", code)).stream().findFirst().orElse(null);
            out.add(suggestion(INFO, "menu-source", "메뉴 원천 후보 " + menuEv.size() + "개", null, menuEv.subList(0, Math.min(10, menuEv.size())),
                    ms == null ? "INFO" : "COVERED"));
        }
        for (Map<String, Object> m : out) {
            m.putIfAbsent("sourceId", t.sourceId());
            m.put("scope", t.name());
        }
        return out;
    }

    private List<Map<String, Object>> moduleSuggestions(String code, Map<String, Object> sys, int offset) {
        Long base = num(sys, "BASE_BE_RUN_ID");
        if (base == null) {
            return List.of();
        }
        Map<String, Object> sug;
        try {
            sug = modules.suggest(code, base);
        } catch (RuntimeException e) {
            return List.of();
        }
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> cands = (List<Map<String, Object>>) sug.get("modules");
        List<Map<String, Object>> fresh = cands.stream().filter(m -> !Boolean.TRUE.equals(m.get("exists"))).toList();
        if (cands.isEmpty()) {
            return List.of();
        }
        Map<String, Object> m = suggestion(MODULES, "modules", fresh.isEmpty() ? "모듈 " + cands.size() + "개 모두 등록됨" : "모듈 후보 " + fresh.size() + "개 추가",
                fresh, List.of("기준 백엔드 RUN #" + base + " 진입점 " + sug.get("entryPoints") + "개, 패키지 루트 " + sug.get("packageRoot"),
                        "후보: " + String.join(", ", fresh.stream().map(x -> String.valueOf(x.get("moduleCode"))).toList())),
                fresh.isEmpty() ? "COVERED" : "NEW");
        m.put("id", "S" + (offset + 1));
        m.put("scope", "기준 RUN #" + base);
        return List.of(m);
    }

    private void rule(List<Map<String, Object>> out, JsonNode values, String key, String label, String value, String evidence) {
        if (value == null || value.isBlank()) {
            return;
        }
        String cur = textOf(values, key);
        out.add(suggestion(RULE, key, label + ": " + value, value, List.of(evidence + (cur == null ? "" : " (현재 " + cur + ")")),
                value.equals(cur) ? "COVERED" : "NEW"));
    }

    private static Map<String, Object> systemField(Map<String, Object> sys, String field, String label, String value, String evidence) {
        String cur = str(sys, field);
        return suggestion(SYSTEM, field, label + ": " + value, value, List.of(evidence + (cur == null ? "" : " (현재 " + cur + ")")),
                value.equalsIgnoreCase(cur) || "SOURCE_CHARSET".equals(field) && "MS949".equals(value) && "x-windows-949".equalsIgnoreCase(cur)
                        ? "COVERED" : "NEW");
    }

    static Map<String, Object> suggestion(String target, String key, String title, Object value, List<String> evidence, String status) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("target", target);
        m.put("key", key);
        m.put("title", title);
        m.put("value", value);
        m.put("evidence", evidence);
        m.put("status", status);
        return m;
    }

    // ------------------------------------------------------------ read

    public List<Map<String, Object>> list(String code, int size) {
        system(code);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : jdbc.queryForList("SELECT P.*, JSON_SERIALIZE(P.RESULT_JSON RETURNING CLOB) AS RESULT_TEXT FROM TB_SYS_PROBE P "
                        + "WHERE SYSTEM_CODE = :c ORDER BY PROBE_ID DESC FETCH FIRST :n ROWS ONLY",
                new MapSqlParameterSource("c", code).addValue("n", Math.max(1, Math.min(size, 50))))) {
            Map<String, Object> v = view(r);
            v.remove("scans");
            out.add(v);
        }
        return out;
    }

    public Map<String, Object> get(String code, long probeId) {
        return view(row(code, probeId));
    }

    /** NEW suggestions of the latest probe (readiness check). */
    public int pending(String code) {
        List<Map<String, Object>> r = jdbc.queryForList("SELECT P.*, JSON_SERIALIZE(P.RESULT_JSON RETURNING CLOB) AS RESULT_TEXT FROM TB_SYS_PROBE P "
                + "WHERE SYSTEM_CODE = :c ORDER BY PROBE_ID DESC FETCH FIRST 1 ROWS ONLY", new MapSqlParameterSource("c", code));
        return r.isEmpty() ? -1 : (int) suggestions(r.get(0)).stream().filter(s -> "NEW".equals(s.get("status"))).count();
    }

    // ------------------------------------------------------------ apply

    /** body {ids:[...], action: APPLY | DISMISS}: applies (or dismisses) NEW suggestions, one result per id. */
    @Transactional
    public Map<String, Object> apply(String code, long probeId, Map<String, Object> body, String user) {
        String u = SysValues.requireUser(user);
        Map<String, Object> row = row(code, probeId);
        Map<String, Object> result = JsonUtil.toMap(SysValues.text(row.get("RESULT_TEXT")));
        List<Map<String, Object>> sugs = suggestions(row);
        List<String> ids = SysValues.list(body.get("ids"));
        if (ids.isEmpty()) {
            throw bad("ids가 필요합니다");
        }
        String action = String.valueOf(body.getOrDefault("action", "APPLY")).toUpperCase(Locale.ROOT);
        if (!"APPLY".equals(action) && !"DISMISS".equals(action)) {
            throw bad("action은 APPLY 또는 DISMISS입니다");
        }
        List<Map<String, Object>> done = new ArrayList<>();
        for (String id : ids) {
            Map<String, Object> s = sugs.stream().filter(x -> id.equals(x.get("id"))).findFirst()
                    .orElseThrow(() -> bad("제안 " + id + "이(가) 없습니다"));
            Map<String, Object> d = new LinkedHashMap<>();
            d.put("id", id);
            if (!"NEW".equals(s.get("status")) && !("DISMISS".equals(action) && "INFO".equals(s.get("status")))) {
                d.put("result", "SKIPPED");
                d.put("message", "상태가 " + s.get("status") + "인 제안입니다");
            } else if ("DISMISS".equals(action)) {
                s.put("status", "DISMISSED");
                d.put("result", "DISMISSED");
            } else {
                d.put("message", applyOne(code, s, u));
                s.put("status", "APPLIED");
                d.put("result", "APPLIED");
            }
            s.put("decidedBy", u);
            done.add(d);
        }
        result.put("suggestions", sugs);
        jdbc.update("UPDATE TB_SYS_PROBE SET RESULT_JSON = JSON(:r), APPLIED_BY = :u, APPLIED_AT = SYSTIMESTAMP WHERE PROBE_ID = :id",
                new MapSqlParameterSource("r", JsonUtil.toJson(result)).addValue("u", u).addValue("id", probeId));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("results", done);
        out.put("probe", get(code, probeId));
        return out;
    }

    @SuppressWarnings("unchecked")
    private String applyOne(String code, Map<String, Object> s, String u) {
        String target = String.valueOf(s.get("target"));
        String key = String.valueOf(s.get("key"));
        Object value = s.get("value");
        switch (target) {
            case EXCLUDE -> {
                Long sourceId = num(s.get("sourceId"));
                if (sourceId == null) {
                    rules.put(code, "source.exclude-dirs", Map.of("value", union(ruleValue(code, "source.exclude-dirs"), value),
                            "memo", "설정 자동 탐지 " + s.get("id")), u);
                    return "시스템 규칙 source.exclude-dirs에 추가했습니다";
                }
                Map<String, Object> cur = sources.list(code, true).stream().filter(x -> sourceId.equals(num(x.get("sourceId")))).findFirst()
                        .orElseThrow(() -> notFound("소스 단위 #" + sourceId + "을(를) 찾을 수 없습니다"));
                Map<String, Object> b = new LinkedHashMap<>(cur);
                b.put("excludeDirs", String.join(",", union(SysValues.list(cur.get("excludeDirs")), value)));
                sources.update(code, sourceId, b, u);
                return "소스 단위 " + cur.get("sourceName") + " 제외 폴더에 추가했습니다";
            }
            case RULE -> {
                rules.put(code, key, Map.of("value", value, "memo", "설정 자동 탐지 " + s.get("id")), u);
                return "분석 규칙 " + key + "을(를) 저장했습니다";
            }
            case SYSTEM -> {
                if (!SYSTEM_FIELDS.contains(key)) {
                    throw bad("적용할 수 없는 항목입니다: " + key);
                }
                jdbc.update("UPDATE TB_SYS_SYSTEM SET " + key + " = :v, MOD_ID = :u, MOD_DT = SYSTIMESTAMP WHERE SYSTEM_CODE = :c",
                        new MapSqlParameterSource("v", value).addValue("u", u).addValue("c", code));
                return "시스템 " + key + " = " + value;
            }
            case MODULES -> {
                List<Map<String, Object>> all = new ArrayList<>(modules.list(code));
                Set<Object> have = new HashSet<>();
                all.forEach(m -> have.add(m.get("moduleCode")));
                int added = 0;
                for (Map<String, Object> m : (List<Map<String, Object>>) value) {
                    if (have.add(m.get("moduleCode"))) {
                        all.add(m);
                        added++;
                    }
                }
                modules.save(code, Map.of("modules", all), u);
                return "모듈 " + added + "개를 추가했습니다";
            }
            default -> throw bad("이 제안은 참고용입니다. 해당 탭에서 직접 설정하세요");
        }
    }

    private List<String> ruleValue(String code, String key) {
        List<Map<String, Object>> r = jdbc.queryForList("SELECT JSON_SERIALIZE(VALUE_JSON RETURNING CLOB) AS V FROM TB_SYS_ANALYZE_RULE "
                + "WHERE SYSTEM_CODE = :c AND RULE_KEY = :k", new MapSqlParameterSource("c", code).addValue("k", key));
        return r.isEmpty() ? List.of() : strings(SettingsTree.parse(SysValues.text(r.get(0).get("V"))));
    }

    static List<String> union(List<String> cur, Object add) {
        LinkedHashSet<String> out = new LinkedHashSet<>(cur);
        out.addAll(SysValues.list(add));
        return new ArrayList<>(out);
    }

    // ------------------------------------------------------------ helpers

    private Map<String, Object> system(String code) {
        List<Map<String, Object>> r = jdbc.queryForList("SELECT * FROM TB_SYS_SYSTEM WHERE SYSTEM_CODE = :c", new MapSqlParameterSource("c", code));
        if (r.isEmpty()) {
            throw notFound("시스템 " + code + "을(를) 찾을 수 없습니다");
        }
        return r.get(0);
    }

    private Map<String, Object> row(String code, long probeId) {
        List<Map<String, Object>> r = jdbc.queryForList("SELECT P.*, JSON_SERIALIZE(P.RESULT_JSON RETURNING CLOB) AS RESULT_TEXT FROM TB_SYS_PROBE P "
                + "WHERE PROBE_ID = :id AND SYSTEM_CODE = :c", new MapSqlParameterSource("id", probeId).addValue("c", code));
        if (r.isEmpty()) {
            throw notFound("탐지 결과 #" + probeId + "을(를) 찾을 수 없습니다");
        }
        return r.get(0);
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> suggestions(Map<String, Object> row) {
        Object l = JsonUtil.toMap(SysValues.text(row.get("RESULT_TEXT"))).get("suggestions");
        List<Map<String, Object>> out = new ArrayList<>();
        if (l instanceof List<?> list) {
            list.forEach(o -> out.add(new LinkedHashMap<>((Map<String, Object>) o)));
        }
        return out;
    }

    private static Map<String, Object> view(Map<String, Object> r) {
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("probeId", num(r, "PROBE_ID"));
        v.put("sourceId", num(r, "SOURCE_ID"));
        v.put("probedAt", r.get("PROBED_AT"));
        v.put("probedBy", r.get("PROBED_BY"));
        v.put("appliedBy", r.get("APPLIED_BY"));
        v.put("appliedAt", r.get("APPLIED_AT"));
        Map<String, Object> res = JsonUtil.toMap(SysValues.text(r.get("RESULT_TEXT")));
        List<Map<String, Object>> sugs = suggestions(r);
        Map<String, Long> counts = new LinkedHashMap<>();
        sugs.forEach(s -> counts.merge(String.valueOf(s.get("status")), 1L, Long::sum));
        v.put("counts", counts);
        v.put("scans", res.get("scans"));
        v.put("suggestions", sugs);
        return v;
    }

    private static Map<String, Object> scanView(Target t, ProbeScanner.Scan s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("sourceId", t.sourceId());
        m.put("name", t.name());
        m.put("root", t.root().toString());
        m.put("files", s.files());
        m.put("truncated", s.truncated());
        Map<String, Integer> ext = new LinkedHashMap<>();
        s.byExt().entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(12).forEach(e -> ext.put(e.getKey(), e.getValue()));
        m.put("byExt", ext);
        m.put("webRoots", s.webRoots());
        m.put("copies", s.copies().stream().map(c -> c.dir() + " ≈ " + c.of()).toList());
        return m;
    }

    private static String textOf(JsonNode values, String key) {
        JsonNode n = values.get(key);
        return n == null || n.isNull() || n.isMissingNode() ? null : n.asString();
    }

    private static List<String> strings(JsonNode n) {
        List<String> out = new ArrayList<>();
        if (n != null && n.isArray()) {
            n.forEach(x -> out.add(x.asString()));
        }
        return out;
    }

    /** Folder name to exclude for a copy: its first build-like segment (localenv/WebContent → localenv), else the last one. */
    static String excludeName(String dir) {
        for (String seg : dir.split("/")) {
            if (ProbeScanner.BUILD_NAMES.contains(seg.toLowerCase(Locale.ROOT))) {
                return seg;
            }
        }
        return last(dir);
    }

    private static String last(String path) {
        int i = path.lastIndexOf('/');
        return Objects.requireNonNull(i < 0 ? path : path.substring(i + 1));
    }
}
