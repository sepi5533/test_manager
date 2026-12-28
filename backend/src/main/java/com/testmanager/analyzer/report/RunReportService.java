package com.testmanager.analyzer.report;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.persist.AnalysisRunMapper;
import com.testmanager.analyzer.persist.RunRecord;
import com.testmanager.analyzer.run.AnalysisRunService;

/**
 * Phase-1 deliverable "파싱·해석률 보고서": JSON for tools, Markdown for people. The sections follow the
 * RUN's source kind: BACKEND (Java · SQL · flows), FRONTEND (screens · menus · calls → backend), FULL (both).
 */
@Service
public class RunReportService {

    private final AnalysisRunService runs;
    private final AnalysisRunMapper mapper;
    private final int maxPerCode;

    /** {key, table, column}: the only values inlined into AnalysisRunMapper.feCount. */
    static final List<String[]> FE_COUNTS = List.of(
            new String[] {"screenTech", "TB_FE_SCREEN", "TECH_TYPE"},
            new String[] {"screenType", "TB_FE_SCREEN", "SCREEN_TYPE"},
            new String[] {"screenParse", "TB_FE_SCREEN", "PARSE_STATUS"},
            new String[] {"elementType", "TB_FE_ELEMENT", "ELEMENT_TYPE"},
            new String[] {"eventType", "TB_FE_EVENT", "EVENT_TYPE"},
            new String[] {"callType", "TB_FE_API_CALL", "CALL_TYPE"},
            new String[] {"callMatch", "TB_FE_API_CALL", "MATCH_STATUS"},
            new String[] {"callResolve", "TB_FE_API_CALL", "URL_RESOLVE"},
            new String[] {"bindingMatch", "TB_FE_PARAM_BINDING", "MATCH_STATUS"},
            new String[] {"menuScreenReach", "TB_FE_MENU_SCREEN", "REACH_TYPE"},
            new String[] {"menuProgramStatus", "TB_FE_MENU_PROGRAM", "MAP_STATUS"},
            new String[] {"screenRelType", "TB_FE_SCREEN_REL", "REL_TYPE"},
            new String[] {"viewResolve", "TB_FE_VIEW_RESOLVE", "RESOLVE_STATUS"});

    public RunReportService(AnalysisRunService runs, AnalysisRunMapper mapper, AnalyzerProperties props) {
        this.runs = runs;
        this.mapper = mapper;
        this.maxPerCode = props.getIssue().getMaxPerCode();
    }

    public Map<String, Object> report(long runId) {
        RunRecord r = runs.get(runId);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("runId", r.getRunId());
        m.put("sourceKind", kind(r));
        m.put("linkedRunId", r.getLinkedRunId());
        m.put("projectCode", r.getProjectCode());
        m.put("branch", r.getBranch());
        m.put("vcsType", r.getVcsType());
        m.put("source", r.getRepoUrl() != null ? r.getRepoUrl() : r.getSourcePath());
        m.put("commitId", r.getCommitId());
        m.put("status", r.getStatus());
        m.put("currentStage", r.getCurrentStage());
        m.put("failedStage", r.getFailedStage());
        m.put("errorCode", r.getErrorCode());
        m.put("errorMessage", r.getErrorMessage());
        m.put("toolVersion", r.getToolVersion());
        m.put("createdAt", String.valueOf(r.getCreatedAt()));
        m.put("finishedAt", String.valueOf(r.getFinishedAt()));
        m.put("stats", JsonUtil.toMap(r.getStatsJson()));
        m.put("issueSummary", mapper.issueSummary(runId));
        m.put("unresolvedTop", mapper.unresolvedByReason(runId, 20));
        m.put("flows", mapper.flowSummary(runId, 100));
        if (!"BACKEND".equals(kind(r))) {
            Map<String, Object> fe = new LinkedHashMap<>();
            for (String[] c : FE_COUNTS) {
                Map<String, Object> counts = new LinkedHashMap<>();
                for (Map<String, Object> x : mapper.feCount(runId, c[1], c[2], c[0])) {
                    counts.put(String.valueOf(x.get("K")), x.get("CNT"));
                }
                fe.put(c[0], counts);
            }
            fe.put("menuCoverage", mapper.feMenuCoverage(runId));
            fe.put("unmatchedCalls", mapper.feUnmatchedCalls(runId, 30));
            fe.put("menusWithoutScreen", mapper.feMenusWithoutScreen(runId, 30));
            m.put("frontend", fe);
        }
        return m;
    }

    @SuppressWarnings("unchecked")
    public String markdown(long runId) {
        Map<String, Object> r = report(runId);
        Map<String, Object> s = (Map<String, Object>) r.get("stats");
        String kind = String.valueOf(r.get("sourceKind"));
        boolean be = !"FRONTEND".equals(kind);
        boolean fe = !"BACKEND".equals(kind);
        int[] no = {0};
        StringBuilder md = new StringBuilder();
        md.append("# ").append(fe && !be ? "화면 분석 보고서" : fe ? "파싱·해석률 + 화면 분석 보고서" : "파싱·해석률 보고서")
                .append(" — RUN ").append(r.get("runId")).append("\n\n");
        md.append("| 항목 | 값 |\n|---|---|\n");
        row(md, "프로젝트 / 브랜치", r.get("projectCode") + " / " + nv(r.get("branch")));
        row(md, "분석 종류", kind + ("FRONTEND".equals(kind) ? " (연결한 백엔드 RUN " + nv(r.get("linkedRunId")) + ")" : ""));
        row(md, "소스 (" + r.get("vcsType") + ")", r.get("source"));
        row(md, "커밋/리비전", r.get("commitId"));
        row(md, "상태", r.get("status") + (r.get("failedStage") != null
                ? " (실패 단계 " + r.get("failedStage") + ", " + r.get("errorCode") + ": " + r.get("errorMessage") + ")" : ""));
        row(md, "소요 시간", s.get("elapsedMillis") == null ? "-" : s.get("elapsedMillis") + " ms");
        row(md, "도구 버전", r.get("toolVersion"));

        if (be) {
            backendSections(md, s, no);
        }
        if (fe) {
            frontendSections(md, s, (Map<String, Object>) r.get("frontend"), no);
        }

        md.append("\n## ").append(++no[0]).append(". 이슈 (단계별 전체 건수)\n\n");
        md.append("| 단계 | 코드별 건수 |\n|---|---|\n");
        Object issues = s.get("issues");
        if (issues instanceof Map<?, ?> im) {
            im.forEach((k, v) -> row(md, k, v));
        }
        md.append("\n저장된 이슈 표본 (코드당 최대 ").append(maxPerCode).append("건 저장, SQL_STANDARD는 전체 저장):\n\n");
        md.append("| 단계 | 심각도 | 코드 | 저장 건수 | 예시 메시지 |\n|---|---|---|---:|---|\n");
        for (Map<String, Object> i : (List<Map<String, Object>>) r.get("issueSummary")) {
            md.append("| ").append(i.get("STAGE")).append(" | ").append(i.get("SEVERITY")).append(" | ")
                    .append(i.get("ISSUE_CODE")).append(" | ").append(i.get("CNT")).append(" | ")
                    .append(esc(i.get("SAMPLE_MESSAGE"))).append(" |\n");
        }

        if (be) {
            md.append("\n## ").append(++no[0]).append(". 미해석·모호 호출 상위 원인\n\n| 상태 | 수신 타입 | 원인 | 건수 |\n|---|---|---|---:|\n");
            for (Map<String, Object> u : (List<Map<String, Object>>) r.get("unresolvedTop")) {
                md.append("| ").append(u.get("RESOLVE_STATUS")).append(" | `").append(u.get("SCOPE_TYPE")).append("` | ")
                        .append(esc(u.get("REASON"))).append(" | ").append(u.get("CNT")).append(" |\n");
            }

            md.append("\n## ").append(++no[0]).append(". 흐름 목록 (최대 100)\n\n| 유형 | 진입 | 단계 | 깊이 | DB | I/F | 검증 | 순환 | 미해석 |\n")
                    .append("|---|---|---:|---:|---:|---:|---:|---:|---:|\n");
            for (Map<String, Object> f : (List<Map<String, Object>>) r.get("flows")) {
                String entry = f.get("URL_PATH") != null ? f.get("HTTP_METHOD") + " " + f.get("URL_PATH")
                        : f.get("ENTRY_DETAIL") != null ? String.valueOf(f.get("ENTRY_DETAIL")) : String.valueOf(f.get("FLOW_KEY"));
                md.append("| ").append(f.get("ENTRY_TYPE")).append(" | ").append(esc(entry)).append(" | ")
                        .append(f.get("STEP_COUNT")).append(" | ").append(f.get("MAX_DEPTH")).append(" | ")
                        .append(f.get("DB_STEP_COUNT")).append(" | ").append(f.get("EXT_IF_COUNT")).append(" | ")
                        .append(f.get("VERIFY_POINT_COUNT")).append(" | ").append(f.get("CYCLE_CUT_COUNT")).append(" | ")
                        .append(f.get("UNRESOLVED_COUNT")).append(" |\n");
            }
        }
        return md.toString();
    }

    private static void backendSections(StringBuilder md, Map<String, Object> s, int[] no) {
        md.append("\n## ").append(++no[0]).append(". 소스·파싱\n\n| 지표 | 값 |\n|---|---:|\n");
        row(md, "Java 파일", s.get("javaFiles"));
        row(md, "파싱 성공 / 실패", s.get("javaFilesParsed") + " / " + s.get("javaParseFailed"));
        row(md, "파싱 성공률(%)", s.get("parseSuccessRate"));
        row(md, "소스 루트", s.get("sourceRoots"));
        row(md, "의존 JAR (발견 / 로딩)", s.get("dependencyJars") + " / " + s.get("loadedJars"));
        row(md, "MS949 대체 디코딩 파일", s.get("fallbackDecodedFiles"));

        md.append("\n## ").append(++no[0]).append(". 심볼 해석\n\n| 지표 | 값 |\n|---|---:|\n");
        row(md, "타입 / 메서드", s.get("types") + " / " + s.get("methods"));
        row(md, "진입점", s.get("entryPoints") + " " + nv(s.get("entryPointsByType")));
        row(md, "호출", s.get("calls"));
        row(md, "**심볼 해석률(%)** — SymbolSolver RESOLVED", s.get("symbolResolutionRate"));
        row(md, "**유효 해석률(%)** — RESOLVED + INFERRED", s.get("effectiveResolutionRate"));
        row(md, "호출 해석 상태", s.get("callsByStatus"));
        row(md, "호출 종류", s.get("callsByKind"));

        md.append("\n## ").append(++no[0]).append(". SQL (MyBatis)\n\n| 지표 | 값 |\n|---|---:|\n");
        row(md, "매퍼 XML", s.get("mapperFiles"));
        row(md, "SQL 문장 (출처별)", s.get("sqlStatements") + " " + nv(s.get("sqlBySource")));
        row(md, "SQL 유형", s.get("sqlByType"));
        row(md, "동적 SQL / ${} 사용", s.get("dynamicSql") + " / " + s.get("dollarBindSql"));
        row(md, "DA 표준 위반 SQL (SELECT *)", s.get("sqlStandardErrors") == null ? "-" : s.get("sqlStandardErrors"));
        row(md, "include 오류", s.get("includeErrors"));
        row(md, "매퍼 메서드 연결 (연결 / 전체, %)", s.get("mapperMethodsLinked") + " / " + s.get("mapperMethods")
                + " (" + s.get("mapperLinkRate") + ")");

        md.append("\n## ").append(++no[0]).append(". 흐름\n\n| 지표 | 값 |\n|---|---:|\n");
        row(md, "흐름 / 단계", s.get("flows") + " / " + s.get("flowSteps"));
        row(md, "검증 포인트 후보", s.get("flowVerifyPoints"));
        row(md, "CYCLE_CUT / 미해석·모호 단계 / 잘린 흐름",
                s.get("flowCycleCuts") + " / " + s.get("flowUnresolvedSteps") + " / " + s.get("flowsTruncated"));
    }

    @SuppressWarnings("unchecked")
    private static void frontendSections(StringBuilder md, Map<String, Object> s, Map<String, Object> fe, int[] no) {
        Map<String, Object> f = fe == null ? Map.of() : fe;
        java.util.function.Function<String, Object> c = k -> counts((Map<String, Object>) f.get(k));
        Map<String, Object> cov = f.get("menuCoverage") instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();

        md.append("\n## ").append(++no[0]).append(". 화면 소스·파싱\n\n| 지표 | 값 |\n|---|---:|\n");
        row(md, "화면 어댑터", s.get("feAdapters"));
        row(md, "화면 수 (기술별)", total((Map<String, Object>) f.get("screenTech")) + " " + c.apply("screenTech"));
        row(md, "화면 유형", c.apply("screenType"));
        row(md, "파싱 상태", c.apply("screenParse"));
        row(md, "화면 요소 (유형별)", s.get("feElements") + " " + c.apply("elementType"));
        row(md, "이벤트·핸들러 (유형별)", s.get("feEvents") + " " + c.apply("eventType"));
        s.forEach((k, v) -> {
            if (k.startsWith("feViewConfig")) {
                row(md, "뷰 설정 (" + k.substring("feViewConfig".length()) + ")", v);
            }
        });

        md.append("\n## ").append(++no[0]).append(". 메뉴 연결\n\n| 지표 | 값 |\n|---|---:|\n");
        row(md, "메뉴 (전체 / URL 있는 메뉴)", nv(cov.get("MENUS")) + " / " + nv(cov.get("WITH_URL")));
        row(md, "**화면이 연결된 메뉴** (URL 있는 메뉴 중, %)", nv(cov.get("WITH_SCREEN")) + " (" + rate(cov.get("WITH_SCREEN"), cov.get("WITH_URL")) + ")");
        row(md, "**Controller가 연결된 메뉴** (URL 있는 메뉴 중, %)", nv(cov.get("WITH_CONTROLLER")) + " (" + rate(cov.get("WITH_CONTROLLER"), cov.get("WITH_URL")) + ")");
        row(md, "메뉴-화면 매핑 (도달 방식별)", s.get("feMenuScreens") + " " + c.apply("menuScreenReach"));
        row(md, "메뉴-프로그램 매핑 (상태별)", s.get("feMenuPrograms") + " " + c.apply("menuProgramStatus"));
        row(md, "미구현 메뉴 후보", s.get("feMenusUnimplemented"));
        if (num(cov.get("MENUS")) == 0) {
            md.append("\n> 메뉴가 0건입니다. 작업 지시 화면 1단계의 \"메뉴 원천\"에서 메뉴 CSV를 올리거나 메뉴 DB 쿼리로 가져온 뒤 다시 분석하세요.\n");
        }

        md.append("\n## ").append(++no[0]).append(". 화면 호출 → 백엔드 연결\n\n| 지표 | 값 |\n|---|---:|\n");
        row(md, "화면 호출 (종류별)", s.get("feCalls") + " " + c.apply("callType"));
        row(md, "**백엔드 진입점 매칭률(%)**", s.get("feCallMatchRate"));
        row(md, "매칭 상태", c.apply("callMatch"));
        row(md, "URL 해석", c.apply("callResolve"));
        row(md, "요청 파라미터 바인딩 (상태별)", c.apply("bindingMatch"));
        row(md, "화면 간 관계 (유형별)", c.apply("screenRelType"));
        row(md, "컨트롤러 뷰 해석 (상태별)", s.get("feViewResolves") + " " + c.apply("viewResolve"));
        row(md, "사람 확정 매핑 누락", s.get("feDecisionsMissing"));

        md.append("\n## ").append(++no[0]).append(". 백엔드와 연결되지 않은 호출 (상위 30)\n\n| 상태 | 메서드 | URL | 건수 | 화면 수 |\n|---|---|---|---:|---:|\n");
        for (Map<String, Object> u : (List<Map<String, Object>>) f.getOrDefault("unmatchedCalls", List.of())) {
            md.append("| ").append(u.get("MATCH_STATUS")).append(" | ").append(u.get("HTTP_METHOD")).append(" | `")
                    .append(esc(u.get("URL"))).append("` | ").append(u.get("CNT")).append(" | ").append(u.get("SCREENS")).append(" |\n");
        }

        md.append("\n## ").append(++no[0]).append(". 화면이 연결되지 않은 메뉴 (상위 30)\n\n| 메뉴 ID | 메뉴명 | 진입 URL |\n|---|---|---|\n");
        for (Map<String, Object> u : (List<Map<String, Object>>) f.getOrDefault("menusWithoutScreen", List.of())) {
            md.append("| ").append(esc(u.get("MENU_ID"))).append(" | ").append(esc(u.get("MENU_NAME"))).append(" | `")
                    .append(esc(u.get("ENTRY_URL"))).append("` |\n");
        }
    }

    /** "{A=3, B=1}" or "-". */
    static String counts(Map<String, Object> m) {
        if (m == null || m.isEmpty()) {
            return "-";
        }
        List<String> parts = new ArrayList<>();
        m.forEach((k, v) -> parts.add(k + "=" + v));
        return "{" + String.join(", ", parts) + "}";
    }

    private static long total(Map<String, Object> m) {
        long t = 0;
        if (m != null) {
            for (Object v : m.values()) {
                t += num(v);
            }
        }
        return t;
    }

    private static long num(Object o) {
        return o instanceof Number n ? n.longValue() : 0;
    }

    static String rate(Object part, Object whole) {
        long w = num(whole);
        return w == 0 ? "-" : String.valueOf(Math.round(num(part) * 1000.0 / w) / 10.0);
    }

    private static String kind(RunRecord r) {
        return r.getSourceKind() == null ? "BACKEND" : r.getSourceKind();
    }

    private static void row(StringBuilder md, Object k, Object v) {
        md.append("| ").append(k).append(" | ").append(esc(v)).append(" |\n");
    }

    private static String nv(Object o) {
        return o == null ? "-" : String.valueOf(o);
    }

    private static String esc(Object o) {
        return o == null ? "-" : String.valueOf(o).replace("|", "\\|").replace("\n", " ");
    }
}
