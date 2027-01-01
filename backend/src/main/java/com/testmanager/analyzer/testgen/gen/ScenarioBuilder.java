package com.testmanager.analyzer.testgen.gen;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.testgen.fact.TestGenFacts;

/** Scenario skeleton (step4 7.1). Deterministic. */
public final class ScenarioBuilder {

    private ScenarioBuilder() {
    }

    public static Spec.Scenario build(TestGenFacts f, QueryPlanner.Plan plan, String bizCode, String owner) {
        var h = f.getHeader();
        Spec.Scenario s = new Spec.Scenario();
        s.setProjectCode(h.getProjectCode());
        s.setBizCode(bizCode);
        s.setFlowKey(h.getFlowKey());
        s.setFlowKeyHash(h.getFlowKeyHash());
        s.setFlowId(h.getUflowId());
        s.setFlowVersionNo(h.getVersionNo() == null ? 0 : h.getVersionNo());
        s.setScenarioName(Texts.cut(name(f), 255));
        s.setBizDesc(Texts.cut(bizDesc(f, plan), 4000));
        s.setProcProcedure(Texts.cut(procedure(f), 4000));
        s.setCallFlowText(FlowDigest.diagram(f));
        s.setOwnerId(owner);
        s.setSource("RULE");
        Map<String, Object> origin = new LinkedHashMap<>();
        origin.put("scenarioName", s.getScenarioName());
        origin.put("bizDesc", s.getBizDesc());
        origin.put("procProcedure", s.getProcProcedure());
        s.setOrigin(origin);
        return s;
    }

    static String name(TestGenFacts f) {
        String t = f.getHeader().getFlowTitle();
        if (t != null && !t.isBlank()) {
            return com.testmanager.analyzer.userflow.MenuTitles.humanize(t.strip());
        }
        if (!f.getSteps().isEmpty()) {
            TestGenFacts.Step entry = f.getSteps().get(0);
            if (entry.bizTerm() != null && !entry.bizTerm().isBlank()) {
                return entry.bizTerm().strip();
            }
            if (entry.methodName() != null) {
                return verbName(entry.methodName());
            }
        }
        return f.getEntryMethodName() != null ? verbName(f.getEntryMethodName()) : f.getHeader().getFlowKey();
    }

    /** codeAjaxSave → "저장 (codeAjaxSave)"; a name without a known verb stays as it is. */
    static String verbName(String method) {
        String a = com.testmanager.analyzer.userflow.MenuTitles.action(null, "/" + method + ".do");
        return a == null || a.equals(method) || a.contains("(" + method + ")") ? (a == null ? method : a) : a + " (" + method + ")";
    }

    /** Business description only (menu, screen and verify targets are separate header items). */
    static String summary(TestGenFacts f) {
        String summary = f.getHeader().getFlowSummary();
        return summary != null && !summary.isBlank() ? summary.strip() : name(f) + " 처리를 진행하면 결과가 정상 반영되는지 확인합니다.";
    }

    static String bizDesc(TestGenFacts f, QueryPlanner.Plan plan) {
        StringBuilder sb = new StringBuilder();
        String summary = f.getHeader().getFlowSummary();
        if (summary != null && !summary.isBlank()) {
            sb.append(summary.strip());
        } else {
            sb.append(name(f)).append(" 처리");
        }
        if (f.menuPath() != null) {
            sb.append("\n실행 메뉴: ").append(f.menuPath());
        } else if (f.getUrlPath() != null) {
            sb.append("\n진입: ").append(f.getHttpMethod() == null ? "" : f.getHttpMethod() + " ").append(f.getUrlPath());
        }
        Set<String> targets = new LinkedHashSet<>();
        for (QueryPlanner.Point p : plan.points()) {
            if ("EXT_IF".equals(p.kind)) {
                targets.add(p.step.label());
            } else {
                String t = p.reflected != null && p.reflected.getTargetTable() != null ? p.reflected.getTargetTable()
                        : p.step.tables() == null || p.step.tables().isEmpty() ? p.step.label() : p.step.tables().get(0);
                targets.add(t + " " + verb(p.step.sqlType()));
            }
        }
        if (!targets.isEmpty()) {
            sb.append("\n검증 대상: ").append(String.join(", ", targets));
        }
        return sb.toString();
    }

    static String verb(String sqlType) {
        if (sqlType == null) {
            return "확인";
        }
        return switch (sqlType) {
            case "INSERT" -> "저장";
            case "UPDATE" -> "변경";
            case "DELETE" -> "삭제";
            case "MERGE" -> "저장·변경";
            case "SELECT" -> "조회";
            default -> "처리";
        };
    }

    static String procedure(TestGenFacts f) {
        Set<Integer> noise = FlowDigest.noise(f);
        FlowDigest.Lines lines = new FlowDigest.Lines();
        if (!f.getPhases().isEmpty()) {
            for (TestGenFacts.Phase ph : f.getPhases()) {
                lines.add(ph.phaseNo() + ". " + (ph.name() == null ? "구간 " + ph.phaseNo() : ph.name()), false);
                for (TestGenFacts.Step s : f.getSteps()) {
                    boolean in = s.phaseNo() != null ? s.phaseNo() == ph.phaseNo() : s.stepSeq() >= ph.fromSeq() && s.stepSeq() <= ph.toSeq();
                    if (in && relevant(s) && !noise.contains(s.stepSeq())) {
                        lines.add("  - " + (s.verifyPoint() ? "[검증] " : "") + s.label(), !s.verifyPoint());
                    }
                }
            }
        } else {
            for (TestGenFacts.Step s : f.getSteps()) {
                if (relevant(s) && !noise.contains(s.stepSeq())) {
                    lines.add((s.verifyPoint() ? "[검증] " : "") + s.label(), !s.verifyPoint());
                }
            }
            return lines.numbered();
        }
        return lines.text();
    }

    /** Steps worth naming in the procedure: user-described, verify points, SQL, external, shallow calls. */
    private static boolean relevant(TestGenFacts.Step s) {
        return s.verifyPoint() || s.bizTerm() != null || s.desc() != null || s.sqlKey() != null || s.external() || s.callDepth() <= 2;
    }
}
