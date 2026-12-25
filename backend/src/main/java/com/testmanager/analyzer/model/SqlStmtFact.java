package com.testmanager.analyzer.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SqlStmtFact {
    private long sqlStmtId;
    private String sqlKey;
    private String sqlSource;       // MYBATIS_XML / MYBATIS_ANNOTATION
    private String stmtType;        // SELECT/INSERT/UPDATE/DELETE
    private String namespace;
    private String stmtId;
    private String filePath;
    private int beginLine;
    private int endLine;
    private String parameterType;
    private String resultType;
    private String rawSql;
    private String staticSql;
    private String normalizedSql;
    private String rawHash;
    private String normHash;
    private boolean dynamic;
    private boolean hasDollar;
    private String dynamicTagsJson;
    /** MyBatis template: includes inlined, dynamic tags kept (XML); rendered with TC inputs at execution. */
    private String templateSql;
}
