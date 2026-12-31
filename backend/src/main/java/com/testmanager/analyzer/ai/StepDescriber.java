package com.testmanager.analyzer.ai;

import java.util.Collection;

import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.model.FlowStep;
import com.testmanager.analyzer.model.MethodFact;
import com.testmanager.analyzer.model.SqlStmtFact;

/**
 * Deterministic step description (design 5.4) for steps the sLLM is not asked about: boundary steps
 * (SQL, external call), unresolved or cut steps, and — in AI-disabled mode or when Pass 1 failed — the
 * first Javadoc sentence or the method name. Stored with AI_SOURCE=RULE and AI_MODEL=RULE.
 */
public final class StepDescriber {

    private StepDescriber() {
    }

    public static String describe(FlowStep s, MethodFact m, SqlStmtFact sql, Collection<String> tables) {
        if (s.getCutReason() != null) {
            return switch (s.getCutReason()) {
                case "CYCLE_CUT" -> "순환 호출로 탐색 중단";
                case "MAX_DEPTH" -> "깊이 상한으로 탐색 중단";
                case "MAX_STEPS" -> "단계 상한으로 탐색 중단";
                default -> s.getCutReason() + "(으)로 탐색 중단";
            };
        }
        String name = s.getStepName() == null ? "" : s.getStepName();
        if ("UNRESOLVED".equals(s.getResolveStatus()) || "AMBIGUOUS".equals(s.getResolveStatus())) {
            return "미해석 호출 " + name + ("AMBIGUOUS".equals(s.getResolveStatus()) ? " (후보 다수)" : "");
        }
        String kind = s.getCallKind() == null ? "" : s.getCallKind();
        if (sql != null) {
            String t = tables == null || tables.isEmpty() ? "" : " " + String.join(", ", tables);
            return Texts.cut(sql.getStmtType() + t + " (" + sql.getSqlKey() + ")", 400);
        }
        switch (kind) {
            case "MAPPER":
                return "매퍼 호출 " + method(name) + " (SQL 미연결)";
            case "JPA_REPO":
                return "저장소 호출 " + method(name);
            case "JDBC":
                return "JDBC 호출 " + method(name);
            case "HTTP":
                return "외부 연계 REST " + name;
            case "MQ_SEND":
                return "외부 연계 MQ " + name;
            case "MAIL":
                return "메일 발송 " + name;
            case "EXT_IF":
                return "외부 연계 " + name;
            default:
                break;
        }
        String doc = firstSentence(m == null ? null : m.getJavadoc());
        return doc != null ? doc : name;
    }

    static String firstSentence(String javadoc) {
        if (javadoc == null) {
            return null;
        }
        String t = javadoc.replaceAll("(?m)^\\s*@\\w+.*$", "").replaceAll("\\s+", " ").strip();
        if (t.isEmpty()) {
            return null;
        }
        int dot = t.indexOf(". ");
        return Texts.cut(dot > 0 ? t.substring(0, dot + 1) : t, 200);
    }

    private static String method(String stepName) {
        int i = stepName.indexOf('#');
        return i < 0 ? stepName : stepName.substring(i + 1);
    }
}
