package com.testmanager.analyzer.ontology;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.config.AnalyzerProperties;

/**
 * Keeps the risks as the risk table workbook has them (docs/ontology 07, 6.4): the workbook is what counts. When it is saved, what differs
 * becomes a new version of POL-RSK-02 and POL-RSK-03 and decisions on the impact of the rated flows, and the RUNs are assessed again. A
 * workbook that is missing, open or wrong changes nothing: the last good values stay and the reason is shown.
 */
@Service
public class RiskSheetService {

    /** Who decided what comes from the workbook. */
    static final String DOCUMENT = "기준표 문서";
    static final String LIKELIHOOD = "POL-RSK-02";
    static final String TABLE = "POL-RSK-03";
    private static final Logger log = LoggerFactory.getLogger(RiskSheetService.class);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** A flow of the latest assessed RUN. */
    record Flow(String key, String proposed) {
    }

    /** What the workbook wants for a flow, and what it decided before. */
    record Decided(String level, String reason) {
    }

    private final NamedParameterJdbcTemplate jdbc;
    private final OntologyActions actions;
    private final OntologyRiskService risks;
    private final AnalyzerProperties props;
    private String seen;
    private volatile Map<String, Object> status = row("state", "NONE");

    public RiskSheetService(DataSource dataSource, OntologyActions actions, OntologyRiskService risks, AnalyzerProperties props) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.actions = actions;
        this.risks = risks;
        this.props = props;
    }

    /** state: NONE not looked for, APPLIED, MISSING, UNREADABLE and WAITING (tried again), INVALID (waits for a corrected file), FAILED. */
    public Map<String, Object> status() {
        return status;
    }

    /** Looks whether the workbook was saved, or a RUN was assessed, since the last time. */
    @Scheduled(initialDelay = 15_000, fixedDelay = 30_000)
    public void follow() {
        try {
            sync();
        } catch (RuntimeException e) { // the next look must come
            log.warn("risk sheet", e);
            status = problem("FAILED", "기준표 문서를 반영하지 못했습니다. 문서를 다시 저장하거나 서버를 다시 시작하면 다시 시도합니다: " + e.getMessage());
        }
    }

    synchronized void sync() {
        String given = props.getOntology().getRiskSheet();
        if (given == null || given.isBlank()) {
            return;
        }
        Path file = find(given);
        if (file == null) {
            seen = null;
            say(problem("MISSING", "기준표 문서가 없습니다: " + given));
            return;
        }
        String system = props.getOntology().getRiskSheetSystem();
        String at;
        RiskSheet sheet;
        String now;
        try {
            at = LocalDateTime.ofInstant(Files.getLastModifiedTime(file).toInstant(), ZoneId.systemDefault()).format(TIME);
            now = Files.getLastModifiedTime(file).toMillis() + "|" + Files.size(file) + "|" + latest(system);
            if (now.equals(seen)) {
                return;
            }
            sheet = RiskSheet.read(Files.readAllBytes(file));
        } catch (IOException e) {
            say(problem("UNREADABLE", "기준표 문서를 읽지 못했습니다. 잠시 뒤 다시 읽습니다: " + e.getMessage()));
            return;
        } catch (RiskSheet.Invalid e) {
            seen = null; // read again each time: cheap, and nothing is recorded
            say(problem("INVALID", e.getMessage()));
            return;
        }
        String name = file.getFileName().toString();
        List<String> warnings = new ArrayList<>(sheet.warnings());
        Map<String, Object> done;
        seen = now; // also when it fails: every try is recorded in the action log
        try {
            done = apply(sheet, name, at, system, warnings);
        } catch (AnalyzerException e) { // a snapshot is being loaded
            seen = null;
            say(problem("WAITING", e.getMessage()));
            return;
        }
        Map<String, Object> s = row("state", "APPLIED", "document", name, "modifiedAt", at, "checkedAt", LocalDateTime.now().format(TIME), "ratings", sheet.ratings().size(), "warnings", warnings);
        s.put("changes", done == null ? List.of() : done.get("changes"));
        say(s);
    }

    /** The path as given, from the folder the server runs in or the one above (backend/). */
    private static Path find(String given) {
        for (Path p : List.of(Path.of(given), Path.of("..").resolve(given))) {
            if (Files.isRegularFile(p)) {
                return p.toAbsolutePath().normalize();
            }
        }
        return null;
    }

    /** The last good state stays visible beside the problem. */
    private Map<String, Object> problem(String state, String message) {
        Map<String, Object> s = row("state", state, "message", message);
        s.put("applied", "APPLIED".equals(status.get("state")) ? status : status.get("applied"));
        return s;
    }

    private void say(Map<String, Object> s) {
        if (!s.get("state").equals(status.get("state")) || !java.util.Objects.equals(s.get("message"), status.get("message")) || "APPLIED".equals(s.get("state"))) {
            log.info("risk sheet: {}", s);
        }
        status = s;
    }

    private Long latest(String system) {
        return jdbc.queryForObject("SELECT MAX(r.RUN_ID) FROM TB_FLOW_RISK r JOIN TB_ANALYSIS_RUN a ON a.RUN_ID = r.RUN_ID WHERE a.PROJECT_CODE = :s", Map.of("s", system), Long.class);
    }

    // ------------------------------------------------------------------ putting it in force

    /** null when the workbook says what is in force already. */
    private Map<String, Object> apply(RiskSheet sheet, String name, String at, String system, List<String> warnings) {
        List<String> policy = differences(FlowRisk.Policy.read(jdbc), sheet);
        Map<String, Decided> to = wanted(sheet, system, warnings);
        Map<String, Decided> from = decided(system);
        if (policy.isEmpty() && from.equals(to)) {
            return null;
        }
        String reason = name + " (" + at + " 저장) 반영";
        return actions.run(new OntologyActions.Request("ACT-12", "APPLY_SHEET", system, DOCUMENT, null, List.of("document:" + name), row("document", name, "modifiedAt", at), reason), () -> {
            // again, now that nobody else writes
            FlowRisk.Policy active = FlowRisk.Policy.read(jdbc);
            List<String> changes = new ArrayList<>(differences(active, sheet));
            if (!sameLikelihood(active, sheet)) {
                version(LIKELIHOOD, name, at, changes, d -> {
                    Map<String, Object> items = new java.util.LinkedHashMap<>();
                    sheet.items().forEach(i -> items.put(i.key(), row("from", i.from(), "weight", i.weight())));
                    d.put("items", items);
                    d.put("high", sheet.high());
                    d.put("medium", sheet.medium());
                });
            }
            if (!active.table().equals(sheet.table())) {
                version(TABLE, name, at, changes, d -> d.put("table", sheet.table()));
            }
            Long be = latest(system);
            Map<String, Object> before = counts(be);
            changes.addAll(impacts(system, be, wanted(sheet, system, new ArrayList<>())));
            FlowRisk.Policy policies = FlowRisk.Policy.read(jdbc);
            Map<Long, String> runs = new TreeMap<>();
            jdbc.query("SELECT DISTINCT r.RUN_ID, a.PROJECT_CODE FROM TB_FLOW_RISK r JOIN TB_ANALYSIS_RUN a ON a.RUN_ID = r.RUN_ID", Map.of(), rs -> {
                runs.put(rs.getLong(1), rs.getString(2));
            });
            runs.forEach((run, sys) -> FlowRisk.assess(jdbc, sys, run, policies));
            return row("changes", changes, "policies", policies.versions(), "runs", new ArrayList<>(runs.keySet()), "before", before, "after", counts(be));
        });
    }

    private Map<String, Object> counts(Long be) {
        Map<String, Object> m = new TreeMap<>();
        jdbc.query("SELECT FINAL_RISK, COUNT(*) FROM TB_FLOW_RISK WHERE RUN_ID = :be GROUP BY FINAL_RISK", new MapSqlParameterSource().addValue("be", be, Types.NUMERIC), rs -> {
            m.put(rs.getString(1), rs.getInt(2));
        });
        return m;
    }

    private static boolean sameLikelihood(FlowRisk.Policy p, RiskSheet s) {
        return p.items().equals(s.items()) && p.high() == s.high() && p.medium() == s.medium();
    }

    /** What the workbook changes in the policies, in words. */
    static List<String> differences(FlowRisk.Policy p, RiskSheet s) {
        List<String> l = new ArrayList<>();
        for (int i = 0; i < p.items().size(); i++) {
            FlowRisk.Item a = p.items().get(i);
            FlowRisk.Item b = s.items().get(i);
            if (a.weight() != b.weight()) {
                l.add(a.label() + " 가중치 " + a.weight() + " → " + b.weight());
            }
            if (!a.from().equals(b.from())) {
                l.add(a.label() + " 기준 " + a.from() + " → " + b.from());
            }
        }
        if (p.high() != s.high()) {
            l.add("높음 점수 " + p.high() + " → " + s.high());
        }
        if (p.medium() != s.medium()) {
            l.add("보통 점수 " + p.medium() + " → " + s.medium());
        }
        for (String i : List.of("H", "M", "L")) {
            if (!p.table().get(i).equals(s.table().get(i))) {
                l.add("영향도 " + i + "의 등급 " + p.table().get(i) + " → " + s.table().get(i));
            }
        }
        return l;
    }

    /** A new version in force. Without a version to go back to: going back is done in the workbook. */
    private void version(String rule, String name, String at, List<String> changes, java.util.function.Consumer<Map<String, Object>> edit) {
        List<String> versions = jdbc.queryForList("SELECT VERSION FROM ONT_RULE_VERSION WHERE RULE_ID = :r", Map.of("r", rule), String.class);
        Map<String, Object> d = JsonUtil.toMap(jdbc.queryForObject("SELECT JSON_SERIALIZE(DEFINITION_JSON RETURNING CLOB) FROM ONT_RULE_VERSION WHERE RULE_ID = :r AND STATUS = 'ACTIVE'", Map.of("r", rule), String.class));
        edit.accept(d);
        d.put("document", name);
        d.put("documentModifiedAt", at);
        jdbc.update("UPDATE ONT_RULE_VERSION SET STATUS = 'RETIRED' WHERE RULE_ID = :r AND STATUS = 'ACTIVE'", Map.of("r", rule));
        jdbc.update("INSERT INTO ONT_RULE_VERSION (RULE_ID, VERSION, LAYER, DEFINITION_JSON, STATUS, CHANGE_REASON, PROPOSED_BY, ACTIVATED_AT) VALUES (:r, :v, 'POL', :d, 'ACTIVE', :why, :u, SYSTIMESTAMP)",
                new MapSqlParameterSource("r", rule).addValue("v", OntologyRuleService.next(versions)).addValue("d", JsonUtil.toJson(d))
                        .addValue("why", Texts.cut(DOCUMENT + " 변경 반영: " + String.join(", ", changes), 1000)).addValue("u", DOCUMENT));
    }

    // ------------------------------------------------------------------ the impact people rated

    /** "POST" and its addresses, whatever separates them. */
    static String address(String call) {
        String[] parts = call.strip().split("[\\s,]+");
        return parts[0].toUpperCase(java.util.Locale.ROOT) + " " + String.join(" ", new TreeSet<>(List.of(parts).subList(1, parts.length)));
    }

    /** Flow → what the workbook says about it. A transaction without exactly one flow of its address is told and left out. */
    static Map<String, Decided> wanted(List<RiskSheet.Rating> ratings, Map<String, List<Flow>> flows, List<String> warnings) {
        Map<String, Decided> m = new TreeMap<>();
        for (RiskSheet.Rating r : ratings) {
            List<Flow> found = flows.getOrDefault(address(r.call()), List.of());
            if (found.size() != 1) {
                warnings.add(RiskSheet.RATINGS + " " + r.no() + "번: 호출 주소가 같은 흐름이 " + (found.isEmpty() ? "최근 분석에 없어" : found.size() + "개라") + " 적용하지 못함 (" + r.call().replaceAll("\\s+", " ") + ")");
                continue;
            }
            String why = Texts.cut(RiskSheet.RATINGS + " " + r.no() + "번: " + (r.reason().isEmpty() ? "판단 이유 없음" : r.reason()), 1000);
            if (m.putIfAbsent(found.get(0).key(), new Decided(r.level(), why)) != null) {
                warnings.add(RiskSheet.RATINGS + " " + r.no() + "번: 앞 번호와 호출 주소가 같아 적용하지 못함");
            }
        }
        return m;
    }

    private Map<String, Decided> wanted(RiskSheet sheet, String system, List<String> warnings) {
        Long be = latest(system);
        return be == null ? Map.of() : wanted(sheet.ratings(), flows(be), warnings);
    }

    private Map<String, List<Flow>> flows(long be) {
        Map<String, List<Flow>> m = new HashMap<>();
        jdbc.query("SELECT NVL(f.HTTP_METHOD, f.ENTRY_TYPE) || ' ' || f.URL_PATH, f.FLOW_KEY, r.IMPACT_PROPOSED FROM TB_FLOW_RISK r JOIN TB_ANALYSIS_FLOW f ON f.FLOW_ID = r.FLOW_ID WHERE r.RUN_ID = :be", Map.of("be", be), rs -> {
            m.computeIfAbsent(address(rs.getString(1)), k -> new ArrayList<>()).add(new Flow(rs.getString(2), rs.getString(3)));
        });
        return m;
    }

    /** Flow → what the workbook decided before. */
    private Map<String, Decided> decided(String system) {
        Map<String, Decided> m = new TreeMap<>();
        String prefix = "flow:" + system + ":";
        jdbc.query("SELECT TARGET_KEY, DECIDED_VALUE, REASON FROM ONT_VALUE_DECISION WHERE KIND = 'FLOW_IMPACT' AND STATUS = 'EFFECTIVE' AND SYSTEM_CODE = :s AND DECIDED_BY = :u",
                Map.of("s", system, "u", DOCUMENT), rs -> {
            m.put(rs.getString(1).substring(prefix.length()), new Decided(rs.getString(2), rs.getString(3)));
        });
        return m;
    }

    private List<String> impacts(String system, Long be, Map<String, Decided> to) {
        Map<String, Decided> from = decided(system);
        List<String> out = new ArrayList<>();
        String prefix = "flow:" + system + ":";
        from.forEach((flow, d) -> {
            if (!to.containsKey(flow)) {
                risks.supersede("FLOW_IMPACT", prefix + flow);
                out.add(d.reason().split(":", 2)[0] + " 영향도 " + d.level() + " → 분석 제안값");
            }
        });
        if (be == null || from.equals(to)) {
            return out;
        }
        long snapshot = jdbc.queryForObject("SELECT NVL(MAX(SNAPSHOT_ID), 0) FROM ONT_SNAPSHOT WHERE SYSTEM_CODE = :s AND BE_RUN_ID = :be", Map.of("s", system, "be", be), Long.class);
        Map<String, String> proposed = new HashMap<>();
        flows(be).values().forEach(l -> l.forEach(f -> proposed.put(f.key(), f.proposed())));
        to.forEach((flow, d) -> {
            if (d.equals(from.get(flow))) {
                return;
            }
            // a request of a person on this flow would put another value over the one of the workbook
            jdbc.update("UPDATE ONT_VALUE_DECISION SET STATUS = 'EXPIRED' WHERE KIND = 'FLOW_IMPACT' AND STATUS = 'REQUESTED' AND TARGET_HASH = STANDARD_HASH(CAST(:k AS VARCHAR2(4000)), 'SHA256')", Map.of("k", prefix + flow));
            risks.insert(system, "FLOW_IMPACT", prefix + flow, d.level(), proposed.get(flow), false, d.reason(), snapshot, DOCUMENT);
            String was = from.containsKey(flow) ? from.get(flow).level() : "분석 제안 " + proposed.get(flow);
            out.add(d.reason().split(":", 2)[0] + " 영향도 " + was + " → " + d.level());
        });
        return out;
    }

    private static Map<String, Object> row(Object... kv) {
        return OntologyQueryService.row(kv);
    }
}
