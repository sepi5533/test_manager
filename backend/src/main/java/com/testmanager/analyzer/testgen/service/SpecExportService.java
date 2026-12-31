package com.testmanager.analyzer.testgen.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import com.testmanager.analyzer.common.XlsxWriter;
import com.testmanager.analyzer.testgen.gen.Spec;
import com.testmanager.analyzer.testgen.persist.SpecRepository;

/**
 * Standard-form workbook of the guide (chapter 9 deliverables): test scenario sheet (chapter 3 items), test case sheet
 * (chapter 4 items with the latest execution result) and the requirement traceability matrix.
 */
@Service
public class SpecExportService {

    static final Map<String, String> TEST_TYPE = Map.of("FUNC", "기능", "INTEGRATION", "연계", "BATCH", "배치", "SECURITY", "보안", "API", "API", "UNIT", "단위");
    static final Map<String, String> RISK = Map.of("H", "높음", "M", "보통", "L", "낮음");
    static final Map<String, String> TC_TYPE = Map.of("NORMAL", "정상", "ALTERNATE", "대안", "EXCEPTION", "예외", "BOUNDARY", "경계");
    static final Map<String, String> EXPECT = Map.of("REFLECTED", "반영", "NOT_REFLECTED", "미반영", "ERROR_LOGGED", "오류 기록");
    static final Map<String, String> CATEGORY = Map.ofEntries(Map.entry("NORMAL", "정상"), Map.entry("BRANCH", "업무 분기"),
            Map.entry("INPUT_ERROR", "입력 오류"), Map.entry("BOUNDARY", "경계값"), Map.entry("PROCESS_ERROR", "처리 오류"),
            Map.entry("EXT_FAIL", "연계 장애"), Map.entry("NOT_FOUND", "대상 없음"), Map.entry("ALREADY_DONE", "이미 처리된 대상"),
            Map.entry("DUPLICATE", "중복 요청"), Map.entry("AUTH", "권한"));
    static final Map<String, String> REVIEW = Map.of("NONE", "미요청", "REQUESTED", "검토 요청", "APPROVED", "승인", "REJECTED", "반려");
    static final Map<String, String> STATUS = Map.of("DRAFT", "작성 중", "READY", "확정", "RETIRED", "폐기");
    static final Map<String, String> COVERAGE = Map.of("NONE", "시나리오 없음", "NOT_RUN", "미실행", "PARTIAL", "일부 실행", "PASS", "통과",
            "FAIL", "실패·차단 있음");

    private final SpecRepository repo;
    private final RequirementService reqs;
    private final NamedParameterJdbcTemplate jdbc;

    public SpecExportService(SpecRepository repo, RequirementService reqs, NamedParameterJdbcTemplate jdbc) {
        this.repo = repo;
        this.reqs = reqs;
        this.jdbc = jdbc;
    }

    /** Workbook of one scenario ({@code scenarioId}) or of the project's scenarios (optionally of one analysis RUN). */
    public byte[] workbook(String projectCode, Long analysisRunId, String scenarioId) {
        List<Spec.Scenario> list = new ArrayList<>();
        if (scenarioId != null && !scenarioId.isBlank()) {
            Spec.Scenario s = repo.load(scenarioId);
            if (s != null) {
                list.add(s);
            }
        } else {
            for (Map<String, Object> r : repo.mapper().selectScenarios(projectCode, null, null, null, null, null, analysisRunId, false, 0, 5000)) {
                if (!"RETIRED".equals(r.get("status"))) {
                    Spec.Scenario s = repo.load(String.valueOf(r.get("scenarioId")));
                    if (s != null) {
                        list.add(s);
                    }
                }
            }
        }
        Map<String, Map<String, Object>> latest = latestResults(projectCode);
        List<List<String>> sRows = new ArrayList<>();
        List<List<String>> cRows = new ArrayList<>();
        for (Spec.Scenario s : list) {
            List<String> tcIds = new ArrayList<>();
            List<String> kinds = new ArrayList<>();
            for (Spec.Case c : s.getCases()) {
                if ("RETIRED".equals(c.getStatus())) {
                    continue;
                }
                tcIds.add(c.getTcId());
                String k = TC_TYPE.getOrDefault(c.getTcType(), c.getTcType());
                if (!kinds.contains(k)) {
                    kinds.add(k);
                }
                Map<String, Object> x = latest.getOrDefault(c.getTcId(), Map.of());
                cRows.add(List.of(c.getTcId(), s.getScenarioId(), v(c.head("reqId")), "", v(c.getTcName()), v(c.getPurpose()),
                        TC_TYPE.getOrDefault(c.getTcType(), v(c.getTcType())) + " · " + CATEGORY.getOrDefault(v(c.head("testCategory")), v(c.head("testCategory"))),
                        v(c.getPriority()), v(c.getPrecondition()), prep(c), v(c.getExecChannel()) + (c.getMenuId() == null ? "" : " · 메뉴 " + c.getMenuId()),
                        v(c.head("extSystems")), procedure(c), inputs(c), EXPECT.getOrDefault(c.getExpectedKind(), v(c.getExpectedKind())) + "\n"
                                + v(c.getVerifyMethod()), str(x.get("summary")), str(x.get("status")), str(x.get("defects")),
                        str(x.get("resultId")), str(x.get("executor")), str(x.get("execDate")), v(c.getReviewerId()),
                        STATUS.getOrDefault(c.getStatus(), v(c.getStatus()))));
            }
            sRows.add(List.of(s.getScenarioId(), v(s.head("reqId")), v(s.head("bizAreaName")) + (s.getBizCode() == null ? "" : " (" + s.getBizCode() + ")"),
                    v(s.head("menuPath")) + (s.head("screenPath") == null ? "" : "\n" + s.head("screenPath")), v(s.getScenarioName()),
                    TEST_TYPE.getOrDefault(v(s.head("testType")), v(s.head("testType"))), String.join(", ", kinds), v(s.head("precondition")),
                    "", v(s.head("extSystems")), v(s.getBizDesc()) + "\n핵심 검증: " + v(s.head("coreTables"))
                            + (v(s.head("sideTables")).isEmpty() ? "" : "\n부수 영향(참고): " + s.head("sideTables")),
                    RISK.getOrDefault(v(s.head("riskLevel")), v(s.head("riskLevel"))) + (s.head("riskReasons") == null ? "" : " (" + s.head("riskReasons") + ")"),
                    String.join(", ", tcIds), v(s.head("businessSteps")), v(s.head("remark")), v(s.getOwnerId()),
                    REVIEW.getOrDefault(s.getReviewStatus(), v(s.getReviewStatus())) + (s.getReviewerId() == null ? "" : " · " + s.getReviewerId()),
                    STATUS.getOrDefault(s.getStatus(), v(s.getStatus())) + " v" + s.getSpecVersion()));
        }
        XlsxWriter x = new XlsxWriter();
        x.sheet("테스트 시나리오", List.of("시나리오 ID", "요구사항 ID", "업무 영역", "모듈·기능(메뉴·화면)", "시나리오명", "테스트 유형", "케이스 구분",
                "사전 조건", "테스트 환경", "연계 시스템", "검증 범위·목표", "위험도·우선순위", "연계 TC ID", "업무 절차", "비고", "담당자", "검토",
                "상태"), sRows, new int[] {14, 14, 16, 30, 28, 9, 16, 36, 12, 16, 44, 18, 30, 40, 16, 10, 16, 10});
        x.sheet("테스트 케이스", List.of("TC ID", "시나리오 ID", "요구사항 ID", "테스트 데이터 ID", "TC명", "테스트 목적", "테스트 유형", "우선순위",
                "사전 조건", "테스트 데이터 준비", "테스트 환경·채널", "연계 시스템", "실행 절차", "입력값", "기대 결과", "실제 결과", "판정", "결함 ID",
                "증적 위치(결과 ID)", "실행자", "실행일", "검토자", "상태"), cRows,
                new int[] {24, 12, 14, 12, 30, 40, 16, 8, 36, 36, 16, 14, 50, 40, 40, 36, 8, 18, 18, 10, 16, 10, 10});
        x.sheet("요구사항 추적성", RTM_HEADER, rtmRows(projectCode, analysisRunId), RTM_WIDTHS);
        return x.toBytes();
    }

    static final List<String> RTM_HEADER = List.of("요구사항 ID", "요구사항명", "업무 영역", "우선순위", "시나리오 ID", "시나리오명", "상태", "TC 수",
            "실행", "통과", "실패", "차단", "미실행", "미해결 결함", "결함 ID", "충족도");
    static final int[] RTM_WIDTHS = {14, 30, 14, 8, 14, 30, 8, 7, 7, 7, 7, 7, 7, 9, 24, 14};

    public byte[] rtmWorkbook(String projectCode, Long analysisRunId) {
        return new XlsxWriter().sheet("요구사항 추적성", RTM_HEADER, rtmRows(projectCode, analysisRunId), RTM_WIDTHS).toBytes();
    }

    List<List<String>> rtmRows(String projectCode, Long analysisRunId) {
        List<List<String>> rows = new ArrayList<>();
        for (Map<String, Object> m : reqs.matrix(projectCode, analysisRunId)) {
            rows.add(List.of(str(m.get("reqId")), str(m.get("reqName")), str(m.get("bizArea")), str(m.get("priority")), str(m.get("scenarioId")),
                    str(m.get("scenarioName")), STATUS.getOrDefault(str(m.get("status")), str(m.get("status"))), str(m.get("tcCount")),
                    str(m.get("executed")), str(m.get("pass")), str(m.get("fail")), str(m.get("block")), str(m.get("notRun")),
                    str(m.get("openDefects")), str(m.get("defectIds")), COVERAGE.getOrDefault(str(m.get("coverage")), str(m.get("coverage")))));
        }
        return rows;
    }

    private Map<String, Map<String, Object>> latestResults(String projectCode) {
        Map<String, Map<String, Object>> out = new LinkedHashMap<>();
        for (Map<String, Object> r : jdbc.queryForList("SELECT x.TC_ID AS \"tcId\", x.RESULT_ID AS \"resultId\", x.EXEC_STATUS AS \"status\", "
                + "x.RESULT_SUMMARY AS \"summary\", x.EXECUTOR_ID AS \"executor\", TO_CHAR(x.EXEC_DATE, 'YYYY-MM-DD HH24:MI') AS \"execDate\", "
                + "(SELECT LISTAGG(d.DEFECT_ID, ', ') WITHIN GROUP (ORDER BY d.DEFECT_ID) FROM TEST_DEFECT_MGMT d WHERE d.RESULT_ID = x.RESULT_ID) "
                + "AS \"defects\" FROM (SELECT r.*, ROW_NUMBER() OVER (PARTITION BY r.TC_ID ORDER BY r.EXEC_DATE DESC) RN FROM TEST_EXEC_RESULT r "
                + "WHERE r.PROJECT_CODE = :p AND r.EXEC_STATUS IN ('PASS', 'FAIL', 'BLOCK')) x WHERE x.RN = 1",
                new MapSqlParameterSource("p", projectCode))) {
            out.put(String.valueOf(r.get("tcId")), r);
        }
        return out;
    }

    private static String procedure(Spec.Case c) {
        List<String> l = new ArrayList<>();
        for (Spec.Step s : c.getSteps()) {
            l.add(s.getStepSeq() + ". [" + s.getActionKind() + "] " + v(s.getActionDesc()) + (s.getExpectedDesc() == null ? "" : " → " + s.getExpectedDesc()));
        }
        return String.join("\n", l);
    }

    private static String inputs(Spec.Case c) {
        for (Spec.Step s : c.getSteps()) {
            if (s.getInput() != null && !s.getInput().isEmpty()) {
                List<String> l = new ArrayList<>();
                s.getInput().forEach((k, val) -> l.add(k + " = " + val));
                return String.join("\n", l);
            }
        }
        return "";
    }

    private static String prep(Spec.Case c) {
        Map<String, Object> p = c.getDataPrep();
        return p == null || p.isEmpty() ? "" : v(p.get("note") == null ? null : String.valueOf(p.get("note"))) + "\n" + v(p.get("sql") == null ? null
                : String.valueOf(p.get("sql")));
    }

    private static String v(String s) {
        return s == null ? "" : s;
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }
}
