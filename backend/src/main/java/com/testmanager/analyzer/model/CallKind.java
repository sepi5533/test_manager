package com.testmanager.analyzer.model;

/** What a call reaches. Boundary kinds become terminal flow steps. */
public enum CallKind {
    INTERNAL, MAPPER, JPA_REPO, JDBC, HTTP, MQ_SEND, MAIL, EXT_IF, ACCESSOR, EXTERNAL, UNKNOWN;

    /** Kinds that leave the system: HTTP, message, mail, and other interfaces named by a rule (file transfer, fixed-length message). */
    private static final java.util.Set<String> EXTERNAL_INTERFACES = java.util.Set.of("HTTP", "MQ_SEND", "MAIL", "EXT_IF");

    /** Whether a stored CALL_KIND (or STEP_TYPE) names an external interface. */
    public static boolean isExternalInterface(String kind) {
        return kind != null && EXTERNAL_INTERFACES.contains(kind);
    }

    public boolean isBoundary() {
        return this == MAPPER || this == JPA_REPO || this == JDBC || isExternalInterface();
    }

    public boolean isDbAccess() {
        return this == MAPPER || this == JPA_REPO || this == JDBC;
    }

    public boolean isExternalInterface() {
        return isExternalInterface(name());
    }
}
