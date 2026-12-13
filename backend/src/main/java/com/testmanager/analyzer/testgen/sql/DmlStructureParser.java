package com.testmanager.analyzer.testgen.sql;

/**
 * Mapper DML → {@link DmlStructure} (step4 5.2.2). {@link #standard()} is JSqlParser first, then the
 * fallback tokenizer for what JSqlParser cannot read (INSERT ALL, RETURNING INTO …), which yields PARTIAL.
 */
public interface DmlStructureParser {

    DmlStructure parse(String mybatisSql);

    static DmlStructureParser standard() {
        JSqlDmlParser primary = new JSqlDmlParser();
        FallbackDmlTokenizer fallback = new FallbackDmlTokenizer();
        return sql -> {
            DmlStructure d = primary.parse(sql);
            if (!DmlStructure.FAILED.equals(d.status())) {
                return d;
            }
            DmlStructure f = fallback.parse(sql);
            return DmlStructure.FAILED.equals(f.status())
                    ? DmlStructure.failed(f.dmlType(), "JSQLPARSER+FALLBACK", d.message())
                    : f;
        };
    }
}
