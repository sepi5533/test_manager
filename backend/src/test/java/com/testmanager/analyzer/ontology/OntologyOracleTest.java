package com.testmanager.analyzer.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import com.testmanager.analyzer.OracleIt;
import com.testmanager.analyzer.api.dto.RunCreateRequest;
import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.run.AnalysisRunService;

/**
 * The regression tests of docs/ontology 08, 7장 on a schema Flyway has just made: a small source is analyzed, loaded, changed, analyzed and
 * loaded again. Every query of the mapping runs here, so a table or column that a migration took away stops the load.
 * Opt-in: scripts/check.sh db
 */
@SpringBootTest
@EnabledIfSystemProperty(named = "it.oracle", matches = "true")
@SuppressWarnings("unchecked")
class OntologyOracleTest {

    private static final String VALIDATOR = "src/main/java/com/example/vacct/support/AccountValidator.java";
    private static final String MAPPER = "src/main/java/com/example/vacct/mapper/VirtualAccountMapper.java";
    /** Everything the store says, without the times and numbers of loading. */
    private static final List<String> CONTENT = List.of(
            "SELECT COUNT(*) || ':' || SUM(ORA_HASH(ENTITY_ID || '|' || ENTITY_KEY || '|' || NAME || '|' || PROPS_JSON || '|' || FROM_SNAPSHOT || '|' || TO_SNAPSHOT)) FROM ONT_ENTITY WHERE SYSTEM_CODE = ?",
            "SELECT COUNT(*) || ':' || SUM(ORA_HASH(RELATION_ID || '|' || REL_NAME || '|' || SOURCE_ID || '|' || TARGET_ID || '|' || QUALIFIER || '|' || CONFIDENCE || '|' || ASSERTION_STATUS || '|' || PROPS_JSON"
                    + " || '|' || FROM_SNAPSHOT || '|' || TO_SNAPSHOT)) FROM ONT_RELATION WHERE SYSTEM_CODE = ?");

    @Autowired
    AnalysisRunService runs;
    @Autowired
    OntologyLoadService loads;
    @Autowired
    OntologyQueryService queries;
    @Autowired
    JdbcTemplate jdbc;

    @Test
    void theStoreFollowsTheSource(@TempDir Path dir) throws Exception {
        String sys = "IT-ONT-" + System.currentTimeMillis() % 100_000_000L;
        OracleIt.register(jdbc, sys);
        copy("/fixtures/vacct", dir);
        Files.writeString(dir.resolve("src/main/java/com/example/vacct/support/Orphan.java"), "package com.example.vacct.support;\npublic class Orphan {\n    public void nobodyCalls() {\n    }\n}\n");
        long first = backend(sys, dir, null);
        scenario(sys, first, "/api/vacct/issue");

        // load, and once more: nothing changes
        Map<String, Object> one = loaded(sys, first, null);
        List<String> before = content(sys);
        Map<String, Object> again = loaded(sys, first, null);
        assertThat(again).containsEntry("snapshotId", one.get("snapshotId")).containsEntry("closedEntities", 0).containsEntry("closedRelations", 0);
        assertThat(content(sys)).isEqualTo(before);
        assertThat((List<?>) queries.retest(sys, null).get("testCases")).isEmpty(); // no change yet
        assertThat(queries.equivalence(sys, null)).containsEntry("comparable", false);

        // a method changes, one goes, an SQL changes
        edit(dir.resolve(VALIDATOR), "\"court\"", "\"court code\"");
        edit(dir.resolve(VALIDATOR), "normalize(req);\n", "req.setCourtCode(req.getCourtCode().trim());\n");
        edit(dir.resolve(VALIDATOR), "    private void normalize(IssueReq req) {\n        req.setCourtCode(req.getCourtCode().trim());\n    }\n", "");
        edit(dir.resolve(MAPPER), "10, '0'", "12, '0'");
        long second = backend(sys, dir, first);
        Map<String, Object> two = loaded(sys, second, null);
        assertThat((Integer) two.get("closedEntities")).isPositive();

        // a RUN assessed before the complexity was counted gets the same risks when it is assessed again
        List<String> risks = risks(second);
        assertThat(risks).isNotEmpty().allSatisfy(r -> assertThat(r).matches(".*\\|[HML]\\|[HML]\\|\\d.*"));
        assertThat(jdbc.update("UPDATE TB_FLOW_RISK SET METHOD_CNT = NULL, SQL_COMPLEXITY = NULL, SQL_CNT = NULL, WRITE_TABLE_CNT = NULL, COMPLEXITY_SCORE = NULL, LIKELIHOOD = 'H' WHERE RUN_ID = ?", second)).isEqualTo(risks.size());
        NamedParameterJdbcTemplate named = new NamedParameterJdbcTemplate(jdbc);
        FlowRisk.Policy policy = FlowRisk.Policy.read(named);
        assertThat(policy.versions()).containsEntry("POL-RSK-02", "2.0.0");
        FlowRisk.assess(named, sys, second, policy);
        assertThat(risks(second)).isEqualTo(risks);

        // the same impact by two ways of calculating
        Map<String, Object> eq = queries.equivalence(sys, null);
        assertThat(eq).containsEntry("comparable", true);
        assertThat((Integer) eq.get("changes")).isGreaterThanOrEqualTo(3);
        assertThat((Integer) eq.get("same")).isPositive();
        assertThat((List<String>) eq.get("onlyOntology")).isEmpty();
        assertThat((List<String>) eq.get("onlyAnalysis")).isEmpty();
        assertThat((List<String>) eq.get("different")).isEmpty();

        // CQ-01: a path to an API, one of several implementations, nobody known to call it, unknown target
        Map<String, Object> method = queries.impactOf(sys, null, "METHOD", key(sys, "Method", "%AccountValidator#check(%"));
        assertThat(method).containsEntry("answer", "영향 있음");
        assertThat((List<Map<String, Object>>) method.get("apis")).anySatisfy(a -> assertThat((String) a.get("name")).contains("/api/vacct/issue"));
        assertThat(queries.impactOf(sys, null, "METHOD", key(sys, "Method", "%EmailSender#send(%"))).containsEntry("answer", "영향 있음");
        assertThat(queries.impactOf(sys, null, "METHOD", key(sys, "Method", "%Orphan#nobodyCalls(%"))).containsEntry("answer", "판단 불가");
        assertThatThrownBy(() -> queries.impactOf(sys, null, "METHOD", "no.Such#thing()")).isInstanceOf(AnalyzerException.class);
        // the method that went is known to the first snapshot only
        assertThat(queries.impactOf(sys, ((Number) one.get("snapshotId")).longValue(), "METHOD", ended(sys, "%#normalize(%"))).containsEntry("answer", "영향 있음");

        // CQ-02
        Map<String, Object> column = queries.impactOfColumn(sys, null, "TB_VACCT", "STAT_CD");
        assertThat(column).containsEntry("answer", "영향 있음");
        assertThat((List<Map<String, Object>>) column.get("apis")).extracting(a -> (String) a.get("name")).anyMatch(n -> n.contains("/api/vacct/search"));
        assertThatThrownBy(() -> queries.impactOfColumn(sys, null, "TB_VACCT", "NO_SUCH")).isInstanceOf(AnalyzerException.class);

        // CQ-05 to CQ-08: the affected flow has its case, so it is not among the untested
        List<Map<String, Object>> cases = (List<Map<String, Object>>) queries.retest(sys, null).get("testCases");
        assertThat(cases).hasSize(1).allSatisfy(c -> assertThat((String) c.get("flowKey")).contains("#issue("));
        assertThat((List<?>) queries.gaps(sys, null).values().stream().filter(List.class::isInstance).findFirst().orElseThrow()).isNotEmpty();
        assertThat((List<Map<String, Object>>) queries.untested(sys, null).get("untested")).noneSatisfy(f -> assertThat((String) f.get("key")).contains("#issue("));

        // a second system of the same source: loaded beside the first, which stays as it was
        before = content(sys);
        String other = sys.replace("ONT", "ON2");
        OracleIt.register(jdbc, other);
        loaded(other, backend(other, dir, null), null);
        assertThat(content(sys)).isEqualTo(before);

        // an older analysis is not loaded over the present
        assertThatThrownBy(() -> loads.load(sys, first, null, "it")).isInstanceOf(AnalyzerException.class).hasMessageContaining("더 최근");
    }

    @Test
    void screensAreJoinedToTheApis() throws Exception {
        String sys = "IT-ONF-" + System.currentTimeMillis() % 100_000_000L;
        OracleIt.register(jdbc, sys);
        Path cosy = Path.of(getClass().getResource("/fixtures/cosy").toURI());
        long be = backend(sys, cosy, null);
        long fe = OracleIt.analyze(runs, new RunCreateRequest(sys, "LOCAL", null, cosy.toString(), null, null, null, "API", "FRONTEND", be, "OFF")).getRunId();
        Map<String, Object> entities = (Map<String, Object>) loaded(sys, be, fe).get("entities");
        assertThat(entities).containsEntry("Screen", 12).containsEntry("Menu", 7);
        for (String rel : List.of("reachesScreen", "callsApi", "hasElement", "invokesHandler", "callsMethod")) {
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM ONT_RELATION WHERE SYSTEM_CODE = ? AND REL_NAME = ?", Long.class, sys, rel)).as(rel).isPositive();
        }
    }

    // ------------------------------------------------------------------ helpers

    private long backend(String sys, Path dir, Long base) throws InterruptedException {
        return OracleIt.analyze(runs, new RunCreateRequest(sys, "LOCAL", null, dir.toString(), null, null, base, "API", "BACKEND", null, "OFF")).getRunId();
    }

    /** Loads; no check of docs/ontology 08, 5장 may fail. */
    private Map<String, Object> loaded(String sys, long be, Long fe) {
        Map<String, Object> r = loads.load(sys, be, fe, "it");
        assertThat(r).as("%s", r.get("failure")).containsEntry("status", "LOADED");
        assertThat((List<Map<String, Object>>) r.get("checks")).hasSizeGreaterThanOrEqualTo(14).noneSatisfy(c -> assertThat(c).containsEntry("result", "실패"));
        return r;
    }

    private List<String> risks(long run) {
        return jdbc.queryForList("SELECT f.FLOW_KEY || '|' || r.LIKELIHOOD || '|' || r.FINAL_RISK || '|' || TO_CHAR(r.COMPLEXITY_SCORE, 'FM990.0') || '|' || r.METHOD_CNT || '|' || r.SQL_COMPLEXITY || '|' || r.SQL_CNT || '|' || r.WRITE_TABLE_CNT"
                + " FROM TB_FLOW_RISK r JOIN TB_ANALYSIS_FLOW f ON f.FLOW_ID = r.FLOW_ID WHERE r.RUN_ID = ? ORDER BY 1", String.class, run);
    }

    private List<String> content(String sys) {
        return CONTENT.stream().map(q -> jdbc.queryForObject(q, String.class, sys)).toList();
    }

    /** A scenario with one case for the flow of a URL. */
    private void scenario(String sys, long run, String url) {
        String id = "IT_" + (100 + run);
        assertThat(jdbc.update("INSERT INTO TEST_SCENARIO_MASTER (SCENARIO_ID, PROJECT_CODE, BIZ_CODE, SCENARIO_NO, SCENARIO_NAME, FLOW_KEY_HASH, FLOW_KEY, FLOW_ID, FLOW_VERSION_NO, SOURCE, HEADER_JSON, REG_ID, MOD_ID)"
                + " SELECT ?, ?, 'IT', 1, '발급', f.FLOW_KEY_HASH, f.FLOW_KEY, f.FLOW_ID, 1, 'USER', '{\"riskLevel\":\"H\"}', 'it', 'it'"
                + " FROM TB_ANALYSIS_FLOW f JOIN TB_SRC_METHOD m ON m.METHOD_ID = f.ENTRY_METHOD_ID WHERE f.RUN_ID = ? AND m.URL_PATH = ?", id, sys, run, url)).isEqualTo(1);
        jdbc.update("INSERT INTO TEST_CASE_SPEC (TC_ID, SCENARIO_ID, TC_NO, TC_KEY, TC_NAME, TC_TYPE, EXPECTED_KIND, EXEC_CHANNEL, PRIORITY, SOURCE, REG_ID, MOD_ID)"
                + " VALUES (?, ?, 1, 'IT', '정상 발급', 'NORMAL', 'REFLECTED', 'API', 'H', 'USER', 'it', 'it')", id + "_01", id);
    }

    private String key(String sys, String cls, String like) {
        return natural(jdbc.queryForObject("SELECT ENTITY_KEY FROM ONT_ENTITY WHERE SYSTEM_CODE = ? AND CLASS_NAME = ? AND ENTITY_KEY LIKE ? AND TO_SNAPSHOT IS NULL", String.class, sys, cls, like));
    }

    private String ended(String sys, String like) {
        return natural(jdbc.queryForObject("SELECT ENTITY_KEY FROM ONT_ENTITY WHERE SYSTEM_CODE = ? AND CLASS_NAME = 'Method' AND ENTITY_KEY LIKE ? AND TO_SNAPSHOT IS NOT NULL", String.class, sys, like));
    }

    private static String natural(String key) {
        return key.split(":", 3)[2];
    }

    private static void edit(Path file, String from, String to) throws IOException {
        String s = Files.readString(file).replace("\r\n", "\n");
        assertThat(s).contains(from);
        Files.writeString(file, s.replace(from, to));
    }

    private void copy(String resource, Path to) throws Exception {
        Path from = Path.of(getClass().getResource(resource).toURI());
        try (Stream<Path> all = Files.walk(from)) {
            all.forEach(p -> {
                try {
                    Path t = to.resolve(from.relativize(p).toString());
                    if (Files.isDirectory(p)) {
                        Files.createDirectories(t);
                    } else {
                        Files.copy(p, t);
                    }
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
        }
    }
}
