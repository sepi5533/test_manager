package com.testmanager.analyzer.model;

/** What a call reaches. Boundary kinds become terminal flow steps. */
public enum CallKind {
    INTERNAL, MAPPER, JPA_REPO, JDBC, HTTP, MQ_SEND, ACCESSOR, EXTERNAL, UNKNOWN;

    public boolean isBoundary() {
        return this == MAPPER || this == JPA_REPO || this == JDBC || this == HTTP || this == MQ_SEND;
    }

    public boolean isDbAccess() {
        return this == MAPPER || this == JPA_REPO || this == JDBC;
    }

    public boolean isExternalInterface() {
        return this == HTTP || this == MQ_SEND;
    }
}
