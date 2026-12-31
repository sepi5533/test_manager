package com.testmanager.analyzer.target;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.exec.unit.UnitCase;
import com.testmanager.analyzer.exec.unit.UnitProject;
import com.testmanager.analyzer.exec.unit.UnitRunner;
import com.testmanager.analyzer.system.SysValues;
import com.testmanager.analyzer.testgen.gen.Spec;
import com.testmanager.analyzer.testgen.persist.SpecRepository;
import com.testmanager.analyzer.testgen.service.TestSpecService;

/**
 * JUnit test cases of common functions, and of methods that hand something to another system (mail, HTTP: a mock server takes it). The expected result of a new case is what the function answers now; it counts only
 * after a person has confirmed it (테스트기능고도화설계서 5.3: a value taken from the source proves nothing by itself).
 */
@Service
public class UnitTestService {

    private static final int MAX = 20;

    private final TestTargetService targets;
    private final TargetScenarios scenarios;
    private final SpecRepository specs;
    private final TestSpecService edit;
    private final UnitProject project;
    private final NamedParameterJdbcTemplate jdbc;
    private final TransactionTemplate tx;

    public UnitTestService(TestTargetService targets, TargetScenarios scenarios, SpecRepository specs, TestSpecService edit, UnitProject project,
                           NamedParameterJdbcTemplate jdbc, TransactionTemplate tx) {
        this.targets = targets;
        this.scenarios = scenarios;
        this.specs = specs;
        this.edit = edit;
        this.project = project;
        this.jdbc = jdbc;
        this.tx = tx;
    }

    /** body {targetIds: [..]} → {scenarios, created, kept, items: [{targetId, name, scenarioId, created, kept, dropped} | {.., skipped}]}. */
    public Map<String, Object> create(String code, Map<String, Object> body, String user) {
        String u = SysValues.requireUser(user);
        Set<Long> ids = ApiTestService.ids(body, MAX);
        List<Map<String, Object>> items = new ArrayList<>();
        int made = 0;
        int created = 0;
        int kept = 0;
        for (long id : ids) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("targetId", id);
            Map<String, Object> t = targets.detail(code, id);
            item.put("name", t.get("name"));
            try {
                String no = unfit(t);
                if (no != null) {
                    throw SysValues.bad(no);
                }
                Drafted d = draft(code, t);
                Map<String, Object> r = tx.execute(s -> scenarios.save(code, t, (outside(t) ? "대외 " : "공통 ") + t.get("name"), outside(t) ? "INTEGRATION" : "UNIT", d.cases(), u));
                item.putAll(r);
                item.put("dropped", d.dropped());
                made++;
                created += (int) r.get("created");
                kept += (int) r.get("kept");
            } catch (AnalyzerException | UnitRunner.Unavailable | IllegalArgumentException e) {
                item.put("skipped", e.getMessage());
            }
            items.add(item);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("scenarios", made);
        out.put("created", created);
        out.put("kept", kept);
        out.put("items", items);
        return out;
    }

    private static String unfit(Map<String, Object> t) {
        return !"COMMON".equals(t.get("type")) && !outside(t) ? "공통 기능이나 대외 인터페이스가 아님" : Boolean.TRUE.equals(t.get("excluded")) ? "테스트에서 제외한 대상: " + t.get("reason")
                : outside(t) && !OutsideCases.KINDS.contains(String.valueOf(t.get("subKind"))) ? "이 연계 방식은 상대 시스템의 연계 규격이 있어야 테스트를 만들 수 있음"
                : !outside(t) && !"METHOD".equals(t.get("subKind")) ? "이벤트 처리: 이벤트를 발생시키는 업무를 실행해 확인"
                : Boolean.FALSE.equals(t.get("runnable")) ? "이 테스트 환경에서는 실행 조건이 맞지 않음: " + t.get("runCondition") : null;
    }

    private static boolean outside(Map<String, Object> t) {
        return "EXTERNAL".equals(t.get("type"));
    }

    private record Drafted(List<Spec.Case> cases, List<String> dropped) {
    }

    /** Runs every input twice: what differs between two runs (random IDs, times) is left out of the comparison. */
    private Drafted draft(String code, Map<String, Object> t) {
        long method = ((Number) t.get("methodId")).longValue();
        List<UnitCase.Param> params = jdbc.query("SELECT PARAM_TYPE, PARAM_NAME FROM TB_METHOD_PARAM WHERE METHOD_ID = :m ORDER BY PARAM_SEQ",
                new MapSqlParameterSource("m", method), (rs, i) -> new UnitCase.Param(rs.getString(1), rs.getString(2)));
        String src = t.get("source") instanceof Map<?, ?> s ? (String) s.get("code") : null;
        boolean isStatic = src != null && Pattern.compile("(?s)^[^{(]*\\bstatic\\b").matcher(src).find();
        OutsideCases.Trial trial = cases -> {
            Map<String, Map<String, Object>> by = new LinkedHashMap<>();
            for (Object o : (List<?>) project.run(code, cases, project.workDir("draft"), false).get("cases")) {
                Map<String, Object> c = map(o);
                by.put(String.valueOf(c.get("id")), c);
            }
            return by;
        };
        List<UnitCases.Draft> drafts = outside(t) ? OutsideCases.of((String) t.get("subKind"), (String) t.get("classFqn"), (String) t.get("methodName"), params, src, wholeClass(code, t), trial)
                : UnitCases.of((String) t.get("classFqn"), (String) t.get("methodName"), params, src, !isStatic);
        List<UnitCase> twice = new ArrayList<>();
        for (int i = 0; i < drafts.size(); i++) {
            twice.add(drafts.get(i).call().as("c" + i + "_a", null));
            twice.add(drafts.get(i).call().as("c" + i + "_b", null));
        }
        Map<String, Map<String, Object>> got = trial.run(twice);
        List<Spec.Case> out = new ArrayList<>();
        List<String> dropped = new ArrayList<>();
        for (int i = 0; i < drafts.size(); i++) {
            UnitCases.Draft d = drafts.get(i);
            Map<String, Object> a = got.getOrDefault("c" + i + "_a", Map.of());
            Map<String, Object> b = got.getOrDefault("c" + i + "_b", Map.of());
            if (a.get("actual") == null) {
                String why = String.valueOf(a.getOrDefault("setupError", a.getOrDefault("error", "실행 결과 없음")));
                if (i == 0) {
                    throw SysValues.bad("일반 값으로 호출하지 못함: " + Texts.cut(why, 500));
                }
                dropped.add(d.name() + ": " + Texts.cut(why, 200));
                continue;
            }
            if (d.key().equals("NO_DATA") && map(got.getOrDefault("c0_a", Map.of()).get("actual")).get("calls") instanceof List<?> l && l.isEmpty()) {
                continue; // no service behind this method
            }
            List<String> ignore = new ArrayList<>();
            unstable("", a.get("actual"), b.get("actual"), ignore);
            out.add(make(t, d, d.call().ignoring(ignore).as("t", map(a.get("actual")))));
        }
        return new Drafted(out, dropped);
    }

    /** Source file of the target's class; null when it is not here. */
    private String wholeClass(String code, Map<String, Object> t) {
        Path dir = project.dirOrNull(code);
        Path f = dir == null || t.get("filePath") == null ? null : dir.resolve((String) t.get("filePath"));
        try {
            return f != null && Files.isRegularFile(f) ? Files.readString(f, StandardCharsets.UTF_8) : null;
        } catch (IOException e) {
            return null;
        }
    }

    static void unstable(String path, Object a, Object b, List<String> out) {
        if (a instanceof Map<?, ?> x && b instanceof Map<?, ?> y && x.keySet().equals(y.keySet())) {
            x.forEach((k, v) -> unstable(path.isEmpty() ? String.valueOf(k) : path + "." + k, v, y.get(k), out));
        } else if (a instanceof List<?> x && b instanceof List<?> y && x.size() == y.size()) {
            for (int i = 0; i < x.size(); i++) {
                unstable(path + "[" + i + "]", x.get(i), y.get(i), out);
            }
        } else if (!Objects.equals(a, b)) {
            out.add(path);
        }
    }

    private static Spec.Case make(Map<String, Object> t, UnitCases.Draft d, UnitCase call) {
        boolean thrown = call.expect().containsKey("throws");
        Spec.Case c = new Spec.Case();
        c.setTcKey("U:UNIT:" + d.key());
        c.setTcType(d.type());
        c.setPriority("NORMAL".equals(d.type()) ? "H" : "M");
        c.setTcName(t.get("name") + " - " + d.name());
        c.setPurpose(outside(t) ? "외부로 보내는 내용, 상대 시스템이 실패했을 때의 처리, 결과 기록이 기대와 같은지 확인" : "공통 메서드를 직접 호출해 반환값, 예외, 의존 서비스 호출이 기대와 같은지 확인");
        c.setPrecondition("기대값은 지금 소스를 실행한 결과로 만든 초안이다. 담당자가 확인하기 전에는 합격으로 판정하지 않는다. DB와 다른 서비스는 모의 객체로 대신한다."
                + (outside(t) ? " 상대 시스템은 모의 서버로 대신하며 실제로 보내지 않는다." : ""));
        c.setExpectedKind(thrown ? "NOT_REFLECTED" : "REFLECTED");
        c.setVerifyMethod("JUnit 항목별 비교");
        c.setExecChannel("UNIT");
        Map<String, Object> target = call.target();
        target.put("confirmed", false);
        Spec.Step s = new Spec.Step();
        s.setActionKind("UNIT_CALL");
        s.setActionDesc("메서드 호출: " + call.classFqn().substring(call.classFqn().lastIndexOf('.') + 1) + "." + call.method());
        s.setTarget(target);
        s.setInput(new LinkedHashMap<>(call.args()));
        s.setExpectedDesc(describe(call.expect()));
        c.getSteps().add(s);
        return c;
    }

    static String describe(Map<String, Object> e) {
        List<?> calls = e.get("calls") instanceof List<?> l ? l : List.of();
        String s = e.get("throws") instanceof Map<?, ?> t ? "예외 " + t.get("type") + (t.get("message") == null ? "" : ": " + t.get("message"))
                : "(반환값 없음)".equals(e.get("return")) ? "예외 없이 끝남" : "반환값 " + (e.get("return") instanceof String x ? x.isEmpty() ? "빈 문자" : x : JsonUtil.toJson(e.get("return")));
        if (e.get("sent") instanceof List<?> l) {
            long ok = l.stream().filter(x -> !String.valueOf(map(x).get("result")).endsWith("거부")).count();
            s += " · 외부 발송 " + ok + "건" + (ok == l.size() ? "" : ", 거부 " + (l.size() - ok) + "건");
        }
        return Texts.cut(s + (calls.isEmpty() ? "" : " · 의존 서비스 호출 " + calls.size() + "건"), 900);
    }

    // ------------------------------------------------------------ expected results

    /** Unit cases of a target with what they expect, and the target's own tests that already call the method. */
    public Map<String, Object> view(String code, long targetId) {
        Map<String, Object> t = targets.detail(code, targetId);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("unfit", unfit(t));
        Spec.Scenario s = specs.loadByFlowKey(code, com.testmanager.analyzer.common.HashUtil.sha256Hex((String) t.get("key")));
        List<Map<String, Object>> cases = new ArrayList<>();
        if (s != null) {
            out.put("scenarioId", s.getScenarioId());
            out.put("scenarioStatus", s.getStatus());
            for (Spec.Case c : s.getCases()) {
                Spec.Step st = "RETIRED".equals(c.getStatus()) ? null : step(c);
                if (st != null) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("tcId", c.getTcId());
                    m.put("name", c.getTcName());
                    m.put("type", c.getTcType());
                    m.put("input", st.getInput());
                    for (String k : List.of("emptyMocks", "stubs", "self", "outside", "ignore", "expect", "confirmed", "confirmedBy", "confirmedAt")) {
                        m.put(k, st.getTarget().get(k));
                    }
                    m.put("expected", describe(map(st.getTarget().get("expect"))));
                    cases.add(m);
                }
            }
        }
        out.put("cases", cases);
        String cls = (String) t.get("classFqn");
        out.put("existing", cls == null ? List.of() : existing(project.dirOrNull(code), cls.substring(cls.lastIndexOf('.') + 1), (String) t.get("methodName")));
        return out;
    }

    private static Spec.Step step(Spec.Case c) {
        return c.getSteps().stream().filter(s -> "UNIT_CALL".equals(s.getActionKind())).findFirst().orElse(null);
    }

    /** body {input?, expect?, stubs?, self?, ignore?, confirmed}: a change of anything that decides the result needs a new confirmation. */
    public Map<String, Object> update(String code, long targetId, String tcId, Map<String, Object> body, String user) {
        String u = SysValues.requireUser(user);
        Map<String, Object> t = targets.detail(code, targetId);
        Spec.Scenario s = specs.loadByFlowKey(code, com.testmanager.analyzer.common.HashUtil.sha256Hex((String) t.get("key")));
        Spec.Case c = s == null ? null : s.getCases().stream().filter(x -> x.getTcId().equals(tcId)).findFirst().orElse(null);
        Spec.Step st = c == null ? null : step(c);
        if (st == null) {
            throw SysValues.bad("이 대상의 테스트 케이스가 아님: " + tcId);
        }
        Map<String, Object> target = new LinkedHashMap<>(st.getTarget());
        for (String k : List.of("stubs", "self", "outside", "expect")) {
            if (body.containsKey(k) && (!"outside".equals(k) || target.containsKey(k))) {
                if (!(body.get(k) instanceof Map<?, ?> m) || "expect".equals(k) && m.containsKey("return") == m.containsKey("throws")) {
                    throw SysValues.bad("expect".equals(k) ? "기대값은 {\"return\": 값} 또는 {\"throws\": {\"type\": .., \"message\": ..}} 중 하나여야 합니다" : k + "는 {이름: 값} 형식이어야 합니다");
                }
                target.put(k, body.get(k));
            }
        }
        if (body.containsKey("ignore")) {
            if (!(body.get("ignore") instanceof List<?>)) {
                throw SysValues.bad("ignore는 경로 목록이어야 합니다");
            }
            target.put("ignore", body.get("ignore"));
        }
        Object input = body.containsKey("input") ? body.get("input") : st.getInput();
        if (input != null && !(input instanceof Map<?, ?>)) {
            throw SysValues.bad("입력값은 {이름: 값} 형식이어야 합니다");
        }
        Map<String, Object> in = input == null ? Map.of() : map(input);
        Set<String> names = new LinkedHashSet<>();
        UnitCase.of("t", "t", target, in).params().forEach(p -> names.add(p.name()));
        if (!names.equals(in.keySet())) {
            throw SysValues.bad("입력값의 이름은 " + String.join(", ", names) + "이어야 합니다");
        }
        boolean ok = Boolean.TRUE.equals(body.get("confirmed"));
        target.put("confirmed", ok);
        target.put("confirmedBy", ok ? u : null);
        target.put("confirmedAt", ok ? java.time.LocalDateTime.now().withNano(0).toString() : null);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("origStepSeq", st.getStepSeq());
        m.put("actionKind", st.getActionKind());
        m.put("actionDesc", st.getActionDesc());
        m.put("target", target);
        m.put("input", in);
        m.put("expectedDesc", describe(map(target.get("expect"))));
        edit.saveSteps(tcId, Map.of("lockVersion", s.getLockVersion(), "steps", List.of(m)), u);
        return view(code, targetId);
    }

    // ------------------------------------------------------------ tests the target already has

    /** Test sources that name the class and call the method; "direct" when the call is written on the class itself. */
    static List<Map<String, Object>> existing(Path dir, String simple, String method) {
        Path root = dir == null ? null : dir.resolve("src/test/java");
        if (root == null || method == null || !Files.isDirectory(root)) {
            return List.of();
        }
        Pattern direct = Pattern.compile("\\b" + Pattern.quote(simple) + "\\s*\\.\\s*" + Pattern.quote(method) + "\\s*\\(");
        Pattern call = Pattern.compile("\\.\\s*" + Pattern.quote(method) + "\\s*\\(");
        Pattern cls = Pattern.compile("\\b" + Pattern.quote(simple) + "\\b");
        List<Map<String, Object>> out = new ArrayList<>();
        try (Stream<Path> s = Files.walk(root)) {
            for (Path p : s.filter(x -> x.toString().endsWith(".java")).sorted().toList()) {
                String text = Files.readString(p, StandardCharsets.UTF_8);
                boolean d = direct.matcher(text).find();
                if (d || cls.matcher(text).find() && call.matcher(text).find()) {
                    out.add(Map.of("file", root.relativize(p).toString().replace('\\', '/'), "direct", d));
                }
            }
        } catch (IOException | java.io.UncheckedIOException e) {
            return List.of();
        }
        out.sort(java.util.Comparator.comparing((Map<String, Object> m) -> !Boolean.TRUE.equals(m.get("direct"))).thenComparing(m -> String.valueOf(m.get("file"))));
        return out.size() > 50 ? out.subList(0, 50) : out;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object o) {
        return o instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }
}
