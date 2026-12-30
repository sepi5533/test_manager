package com.testmanager.analyzer.ontology;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.config.AnalyzerProperties;

/**
 * Keeps the risks of every system as its risk table workbook has them (docs/ontology 07, 6.4): the workbook is what counts. When it is saved
 * or put in on the screen, what differs becomes the policy of the system (TB_RISK_POLICY) and decisions on the impact of the rated flows,
 * and its RUNs are assessed again. A workbook that is missing or wrong changes nothing: the last good values stay and the reason is shown.
 * A system without a workbook follows the common policies.
 */
@Service
public class RiskSheetService {

    /** Who decided what comes from the workbook. */
    static final String DOCUMENT = "기준표 문서";
    private static final Logger log = LoggerFactory.getLogger(RiskSheetService.class);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int MAX_ROWS = 200;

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
    private final Map<String, String> seen = new ConcurrentHashMap<>(); // system → file and RUN looked at last
    private final Map<String, Map<String, Object>> status = new ConcurrentHashMap<>();

    public RiskSheetService(DataSource dataSource, OntologyActions actions, OntologyRiskService risks, AnalyzerProperties props) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.actions = actions;
        this.risks = risks;
        this.props = props;
    }

    /** state: NONE no workbook, APPLIED, MISSING, UNREADABLE and WAITING (tried again), INVALID (waits for a corrected file), FAILED. */
    public Map<String, Object> status(String system) {
        return status.getOrDefault(system, row("state", "NONE"));
    }

    // ------------------------------------------------------------------ following the file

    /** Looks whether a workbook was saved, or a RUN was assessed, since the last time. */
    @Scheduled(initialDelay = 15_000, fixedDelay = 30_000)
    public void follow() {
        List<String> systems;
        try {
            systems = jdbc.queryForList("SELECT SYSTEM_CODE FROM TB_SYS_SYSTEM ORDER BY SYSTEM_CODE", Map.of(), String.class);
        } catch (RuntimeException e) { // the next look must come
            log.warn("risk sheet: {}", e.toString());
            return;
        }
        systems.forEach(s -> follow(s, null));
    }

    private synchronized void follow(String system, String user) {
        try {
            sync(system, user);
        } catch (RuntimeException e) {
            log.warn("risk sheet of {}", system, e);
            say(system, problem(system, "FAILED", "기준표 문서를 반영하지 못했습니다. 문서를 다시 저장하거나 서버를 다시 시작하면 다시 시도합니다: " + e.getMessage()));
        }
    }

    private void sync(String system, String user) {
        Path file = file(system);
        if (!Files.isRegularFile(file)) {
            seen.remove(system);
            // only a workbook that was there or is named in the configuration is missed
            if (configured(system) || !"NONE".equals(status(system).get("state"))) {
                say(system, problem(system, "MISSING", "기준표 문서가 없습니다: " + file));
            }
            return;
        }
        String at;
        RiskSheet sheet;
        String now;
        try {
            at = modified(file);
            now = Files.getLastModifiedTime(file).toMillis() + "|" + Files.size(file) + "|" + latest(system);
            if (now.equals(seen.get(system))) {
                return;
            }
            sheet = RiskSheet.read(Files.readAllBytes(file));
        } catch (IOException e) {
            say(system, problem(system, "UNREADABLE", "기준표 문서를 읽지 못했습니다. 잠시 뒤 다시 읽습니다: " + e.getMessage()));
            return;
        } catch (RiskSheet.Invalid e) {
            seen.remove(system); // read again each time: cheap, and nothing is recorded
            say(system, problem(system, "INVALID", e.getMessage()));
            return;
        }
        String name = file.getFileName().toString();
        List<String> warnings = new ArrayList<>(sheet.warnings());
        Map<String, Object> done;
        seen.put(system, now); // also when it fails: every try is recorded in the action log
        try {
            done = apply(sheet, name, at, system, user, warnings);
        } catch (AnalyzerException e) { // a snapshot is being loaded
            seen.remove(system);
            say(system, problem(system, "WAITING", e.getMessage()));
            return;
        }
        Map<String, Object> s = row("state", "APPLIED", "document", name, "modifiedAt", at, "checkedAt", LocalDateTime.now().format(TIME), "ratings", sheet.ratings().size(), "warnings", warnings);
        s.put("changes", done == null ? List.of() : done.get("changes"));
        say(system, s);
    }

    private boolean configured(String system) {
        String given = props.getOntology().getRiskSheet();
        return given != null && !given.isBlank() && system.equals(props.getOntology().getRiskSheetSystem());
    }

    /**
     * Where the workbook of the system is, or would be: the configured one from the folder the server runs in or the one above (backend/),
     * for the others risk-sheet/{system}.xlsx of the workspace.
     */
    private Path file(String system) {
        if (configured(system)) {
            Path given = Path.of(props.getOntology().getRiskSheet());
            List<Path> places = List.of(given, Path.of("..").resolve(given));
            return places.stream().filter(Files::isRegularFile).findFirst().or(() -> places.stream().filter(p -> p.toAbsolutePath().getParent() != null && Files.isDirectory(p.toAbsolutePath().getParent())).findFirst())
                    .orElse(given).toAbsolutePath().normalize();
        }
        return folder().resolve(system + ".xlsx");
    }

    private Path folder() {
        return Path.of(props.getWorkspaceDir(), "risk-sheet").toAbsolutePath().normalize();
    }

    private static String modified(Path file) throws IOException {
        return LocalDateTime.ofInstant(Files.getLastModifiedTime(file).toInstant(), ZoneId.systemDefault()).format(TIME);
    }

    /** The last good state stays visible beside the problem. */
    private Map<String, Object> problem(String system, String state, String message) {
        Map<String, Object> last = status(system);
        Map<String, Object> s = row("state", state, "message", message);
        s.put("applied", "APPLIED".equals(last.get("state")) ? last : last.get("applied"));
        return s;
    }

    private void say(String system, Map<String, Object> s) {
        Map<String, Object> last = status(system);
        if (!s.get("state").equals(last.get("state")) || !Objects.equals(s.get("message"), last.get("message")) || "APPLIED".equals(s.get("state"))) {
            log.info("risk sheet of {}: {}", system, s);
        }
        status.put(system, s);
    }

    // ------------------------------------------------------------------ the screen: what is in force, a new workbook, putting one in

    /** Everything the tab shows. */
    public Map<String, Object> info(String system) {
        known(system);
        Path file = file(system);
        Long be = latest(system);
        FlowRisk.Policy p = FlowRisk.Policy.read(jdbc, system);
        Map<String, Object> out = row("systemCode", system, "status", status(system), "path", file.toString(), "exists", Files.isRegularFile(file), "beRunId", be, "decisionsEnabled", actions.decisionsEnabled());
        out.put("own", p.versions().containsKey("RISK-SHEET"));
        out.put("policy", row("items", p.items(), "high", p.high(), "medium", p.medium(), "table", p.table(), "sharedFlows", p.sharedFlows()));
        out.put("counts", counts(be));
        List<Map<String, Object>> ratings = new ArrayList<>();
        try {
            if (Files.isRegularFile(file)) {
                byte[] bytes = Files.readAllBytes(file);
                Map<String, String> names = new HashMap<>();
                RiskSheet.notes(bytes).transactions().forEach(t -> names.put(t.get("번호"), t.getOrDefault("거래", "")));
                Map<String, List<Flow>> flows = be == null ? Map.of() : flows(be);
                Map<String, OntologyRiskService.Risk> now = be == null ? Map.of() : risks.risks(be, system, null);
                for (RiskSheet.Rating r : RiskSheet.read(bytes).ratings()) {
                    List<Flow> f = flows.getOrDefault(address(r.call()), List.of());
                    OntologyRiskService.Risk risk = f.size() == 1 ? now.get(f.get(0).key()) : null;
                    ratings.add(row("no", r.no(), "name", names.get(String.valueOf(r.no())), "call", r.call().replaceAll("\\s+", " "), "level", r.level(), "reason", r.reason(), "proposed", risk == null ? null : risk.proposed(), "likelihood",
                            risk == null ? null : risk.likelihood(), "risk", risk == null ? null : risk.risk()));
                }
            }
        } catch (IOException | RiskSheet.Invalid e) {
            log.debug("risk sheet of {}: {}", system, e.toString()); // the status says so
        }
        out.put("ratings", ratings);
        out.put("history", jdbc.query("SELECT TO_CHAR(REQUESTED_AT, 'YYYY-MM-DD HH24:MI:SS'), REQUESTED_BY, REASON, JSON_SERIALIZE(RESULT_JSON RETURNING CLOB) FROM ONT_ACTION_LOG WHERE OPERATION = 'APPLY_SHEET' AND STATUS = 'SUCCESS'"
                + " AND SYSTEM_CODE = :s ORDER BY ACTION_LOG_ID DESC FETCH FIRST 20 ROWS ONLY", Map.of("s", system), (rs, i) -> {
            Map<String, Object> r = JsonUtil.toMap(rs.getString(4));
            return row("at", rs.getString(1), "by", rs.getString(2), "reason", rs.getString(3), "changes", r.get("changes"), "before", r.get("before"), "after", r.get("after"));
        }));
        return out;
    }

    private void known(String system) {
        if (jdbc.queryForObject("SELECT COUNT(*) FROM TB_SYS_SYSTEM WHERE SYSTEM_CODE = :s", Map.of("s", system), Long.class) == 0) {
            throw new AnalyzerException(ErrorCode.API_004, "시스템이 없습니다: " + system);
        }
    }

    /** The workbook in use as it is. */
    public Path document(String system) {
        known(system);
        Path file = file(system);
        if (!Files.isRegularFile(file)) {
            throw new AnalyzerException(ErrorCode.API_004, "적용한 기준표가 없습니다. 기초 문서를 만들어 평가한 뒤 적용하세요");
        }
        return file;
    }

    /** A new workbook to fill in: values in force, the transactions rated so far and all others, or others up to the size. Changes nothing. */
    public byte[] draft(String system, Integer size) {
        known(system);
        if (size != null && (size < 5 || size > MAX_ROWS)) {
            throw new AnalyzerException(ErrorCode.API_001, "평가할 거래 수는 5건부터 " + MAX_ROWS + "건까지입니다");
        }
        Long be = latest(system);
        if (be == null) {
            throw new AnalyzerException(ErrorCode.API_004, "리스크를 산정한 분석이 없습니다. 분석 결과를 온톨로지에 적재한 뒤 만드세요 (온톨로지 조회 > 적재 이력)");
        }
        RiskSheet.Notes notes = RiskSheet.Notes.NONE;
        Path file = file(system);
        if (Files.isRegularFile(file)) {
            try {
                notes = RiskSheet.notes(Files.readAllBytes(file));
            } catch (IOException | RiskSheet.Invalid e) { // without it the ratings would silently be left out
                throw new AnalyzerException(ErrorCode.API_001, "지금 기준표의 평가를 읽지 못해 새 문서를 만들지 않았습니다: " + e.getMessage());
            }
        }
        Map<String, OntologyRiskService.Risk> all = risks.risks(be, system, null);
        List<RiskSheetWriter.Row> rows = RiskSheetDraft.rows(jdbc, system, be, all, notes, size == null ? Integer.MAX_VALUE : size);
        return RiskSheetWriter.write(system, be, rows, FlowRisk.Policy.read(jdbc, system), notes, size == null ? all.size() - rows.size() : null);
    }

    /** What putting the workbook in would change. Reads only. */
    public Map<String, Object> preview(String system, byte[] xlsx) {
        known(system);
        RiskSheet sheet = parse(xlsx);
        FlowRisk.Policy active = FlowRisk.Policy.read(jdbc, system);
        FlowRisk.Policy next = policy(active, sheet);
        Long be = latest(system);
        List<String> warnings = new ArrayList<>(sheet.warnings());
        Map<String, Decided> to = wanted(sheet, system, warnings);
        Map<String, Object> before = new TreeMap<>(Map.of("H", 0, "M", 0, "L", 0));
        Map<String, Object> after = new TreeMap<>(before);
        List<Map<String, Object>> flows = new ArrayList<>();
        if (be != null) {
            for (OntologyRiskService.Risk r : risks.risks(be, system, null).values()) {
                String impact = to.containsKey(r.key()) ? to.get(r.key()).level() : "DOCUMENT".equals(r.impactBy()) ? r.proposed() : r.impact();
                String risk = next.risk(impact, next.likelihood(r.defects(), next.score(r.size())));
                before.merge(r.risk(), 1, (a, b) -> (Integer) a + (Integer) b);
                after.merge(risk, 1, (a, b) -> (Integer) a + (Integer) b);
                if (!risk.equals(r.risk()) || !impact.equals(r.impact())) {
                    flows.add(row("name", r.name(), "impactFrom", r.impact(), "impactTo", impact, "riskFrom", r.risk(), "riskTo", risk));
                }
            }
        }
        flows.sort(Comparator.comparing((Map<String, Object> f) -> f.get("riskFrom").equals(f.get("riskTo"))).thenComparing(f -> String.valueOf(f.get("name"))));
        return row("ratings", sheet.ratings().size(), "policyChanges", differences(active, sheet), "reasonsChanged", !decided(system).equals(to), "warnings", warnings, "beRunId", be, "before", before, "after", after, "changedFlows", flows.size(),
                "flows", new ArrayList<>(flows.subList(0, Math.min(MAX_ROWS, flows.size()))));
    }

    /** Makes it the workbook of the system and puts it in force. The one before is kept in risk-sheet/history of the workspace. */
    public Map<String, Object> replace(String system, byte[] xlsx, String original, String user) {
        known(system);
        actions.requireDecisions();
        if (user == null || user.isBlank() || user.length() > 50) {
            throw new AnalyzerException(ErrorCode.API_001, "X-User 헤더 필요 (50자까지)");
        }
        parse(xlsx);
        Path file = file(system);
        Path kept = null;
        synchronized (this) {
            try {
                Files.createDirectories(file.getParent());
                if (Files.isRegularFile(file)) {
                    kept = folder().resolve("history").resolve(system + "_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS")) + ".xlsx");
                    Files.createDirectories(kept.getParent());
                    Files.copy(file, kept);
                }
                Path part = Files.createTempFile(file.getParent(), "risk-sheet", ".tmp");
                try {
                    Files.write(part, xlsx);
                    Files.move(part, file, StandardCopyOption.REPLACE_EXISTING);
                } finally {
                    Files.deleteIfExists(part);
                }
            } catch (IOException e) {
                throw new AnalyzerException(ErrorCode.ONT_002, "기준표 문서를 바꾸지 못했습니다. 서버의 문서가 Excel에서 열려 있으면 닫고 다시 적용하세요: " + file, e);
            }
            seen.remove(system);
            follow(system, user.strip());
        }
        Map<String, Object> out = row("status", status(system), "keptAs", kept == null ? null : kept.toString());
        actions.record("ACT-12", "REPLACE_SHEET", system, user.strip(), List.of("document:" + file.getFileName()), row("uploaded", original, "keptAs", out.get("keptAs")), "화면에서 기준표 적용", "SUCCESS", row("state", status(system).get("state")));
        return out;
    }

    private static RiskSheet parse(byte[] xlsx) {
        if (xlsx == null || xlsx.length == 0) {
            throw new AnalyzerException(ErrorCode.API_001, "엑셀 문서를 고르세요");
        }
        try {
            return RiskSheet.read(xlsx);
        } catch (IOException | RiskSheet.Invalid e) {
            throw new AnalyzerException(ErrorCode.API_001, "기준표를 적용할 수 없습니다: " + e.getMessage());
        }
    }

    private Long latest(String system) {
        return jdbc.queryForObject("SELECT MAX(r.RUN_ID) FROM TB_FLOW_RISK r JOIN TB_ANALYSIS_RUN a ON a.RUN_ID = r.RUN_ID WHERE a.PROJECT_CODE = :s", Map.of("s", system), Long.class);
    }

    // ------------------------------------------------------------------ putting it in force

    /** null when the workbook says what is in force already. user: who put it in, null when the file was edited. */
    private Map<String, Object> apply(RiskSheet sheet, String name, String at, String system, String user, List<String> warnings) {
        List<String> policy = differences(FlowRisk.Policy.read(jdbc, system), sheet);
        Long run = latest(system);
        if (run == null && !sheet.ratings().isEmpty()) {
            warnings.add("리스크를 산정한 분석이 없어 거래별 영향도는 적재한 뒤에 적용됩니다");
        }
        Map<String, Decided> to = wanted(sheet, system, warnings);
        if (policy.isEmpty() && decided(system).equals(to)) {
            return null;
        }
        String reason = name + " (" + at + " 저장) 반영";
        return actions.run(new OntologyActions.Request("ACT-12", "APPLY_SHEET", system, user == null ? DOCUMENT : user, null, List.of("document:" + name), row("document", name, "modifiedAt", at), reason), () -> {
            // again, now that nobody else writes
            FlowRisk.Policy active = FlowRisk.Policy.read(jdbc, system);
            List<String> changes = new ArrayList<>(differences(active, sheet));
            if (!changes.isEmpty()) {
                version(system, sheet, name, changes, user == null ? DOCUMENT : user);
            }
            Long be = latest(system);
            Map<String, Object> before = counts(be);
            changes.addAll(impacts(system, be, wanted(sheet, system, new ArrayList<>())));
            FlowRisk.Policy policies = FlowRisk.Policy.read(jdbc, system);
            List<Long> runs = jdbc.queryForList("SELECT DISTINCT r.RUN_ID FROM TB_FLOW_RISK r JOIN TB_ANALYSIS_RUN a ON a.RUN_ID = r.RUN_ID WHERE a.PROJECT_CODE = :s ORDER BY 1", Map.of("s", system), Long.class);
            runs.forEach(r -> FlowRisk.assess(jdbc, system, r, policies));
            return row("changes", changes, "policies", policies.versions(), "runs", runs, "before", before, "after", counts(be));
        });
    }

    private static FlowRisk.Policy policy(FlowRisk.Policy p, RiskSheet s) {
        return new FlowRisk.Policy(s.items(), p.sharedFlows(), s.high(), s.medium(), s.table(), p.versions());
    }

    private Map<String, Object> counts(Long be) {
        Map<String, Object> m = new TreeMap<>();
        jdbc.query("SELECT FINAL_RISK, COUNT(*) FROM TB_FLOW_RISK WHERE RUN_ID = :be GROUP BY FINAL_RISK", new MapSqlParameterSource().addValue("be", be, Types.NUMERIC), rs -> {
            m.put(rs.getString(1), rs.getInt(2));
        });
        return m;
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

    /** The values of the workbook become those of the system; the ones before are kept. */
    private void version(String system, RiskSheet sheet, String name, List<String> changes, String user) {
        Map<String, Object> items = new LinkedHashMap<>();
        sheet.items().forEach(i -> items.put(i.key(), row("from", i.from(), "weight", i.weight())));
        jdbc.update("UPDATE TB_RISK_POLICY SET STATUS = 'RETIRED' WHERE SYSTEM_CODE = :s AND STATUS = 'ACTIVE'", Map.of("s", system));
        jdbc.update("INSERT INTO TB_RISK_POLICY (SYSTEM_CODE, POLICY_NO, DEFINITION_JSON, STATUS, DOCUMENT_NAME, CHANGE_REASON, REG_ID)"
                + " VALUES (:s, (SELECT NVL(MAX(POLICY_NO), 0) + 1 FROM TB_RISK_POLICY WHERE SYSTEM_CODE = :s), :d, 'ACTIVE', :n, :why, :u)",
                new MapSqlParameterSource("s", system).addValue("d", JsonUtil.toJson(row("items", items, "high", sheet.high(), "medium", sheet.medium(), "table", sheet.table()))).addValue("n", Texts.cut(name, 300))
                        .addValue("why", Texts.cut(String.join(", ", changes), 1000)).addValue("u", user));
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
