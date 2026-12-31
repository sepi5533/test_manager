package com.testmanager.analyzer.ai.structure;

import java.util.List;

/**
 * Flow structure model (design 10.2): entry, menu/screen context, steps with labels and verify
 * suggestions, and business phases. Built either from the agent's in-memory result or from stored rows
 * (RAW_METHOD_MATRIX + TB_AI_FLOW_PHASE + TB_AI_FLOW_SUMMARY), so the API can re-render with options.
 */
public record FlowStructure(String entryType, String httpMethod, String url, List<Ui> ui, List<Node> steps,
                            List<Phase> phases) {

    public record Ui(String menuPath, String role, String event) {
    }

    /**
     * @param className simple class name (participant), {@code null} for boundary steps
     * @param kind      CALL_KIND of the step (MAPPER, JPA_REPO, JDBC, HTTP, MQ_SEND, MAIL, EXT_IF, INTERNAL …)
     * @param sqlType   statement type of the linked SQL (SELECT / INSERT …) or null
     * @param tables    tables of the linked SQL
     * @param suggest   Y / N / REVIEW
     */
    public record Node(int seq, Integer parent, int depth, String className, String name, String kind,
                       String sqlType, List<String> tables, String label, String suggest) {

        public boolean db() {
            return "MAPPER".equals(kind) || "JPA_REPO".equals(kind) || "JDBC".equals(kind);
        }

        public boolean ext() {
            return com.testmanager.analyzer.model.CallKind.isExternalInterface(kind);
        }

        public boolean write() {
            return ext() || (sqlType != null && !"SELECT".equalsIgnoreCase(sqlType));
        }
    }

    public record Phase(int no, String name, int fromSeq, int toSeq) {
        public boolean contains(int seq) {
            return seq >= fromSeq && seq <= toSeq;
        }
    }
}
