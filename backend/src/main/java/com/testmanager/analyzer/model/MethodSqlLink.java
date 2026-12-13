package com.testmanager.analyzer.model;

/** TB_METHOD_SQL_MAP row. */
public record MethodSqlLink(long methodId, long sqlStmtId, String mapRule, String confidence) {
}
