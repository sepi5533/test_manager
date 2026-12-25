package com.testmanager.analyzer.sql;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.LongSupplier;
import java.util.stream.Collectors;

import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.HashUtil;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.extract.Annotations;
import com.testmanager.analyzer.extract.TypeIndex;
import com.testmanager.analyzer.extract.TypeInfo;
import com.testmanager.analyzer.model.CallFact;
import com.testmanager.analyzer.model.CallKind;
import com.testmanager.analyzer.model.IssueCollector;
import com.testmanager.analyzer.model.MethodFact;
import com.testmanager.analyzer.model.MethodSqlLink;
import com.testmanager.analyzer.model.SqlStmtFact;
import com.testmanager.analyzer.source.SourceFile;

/**
 * Phase-1 SQL collection (design 5.1-5.2): MyBatis XML statements and mapper annotations,
 * &lt;sql&gt; fragment index → &lt;include&gt; substitution → ALL_BRANCHES expansion, and the
 * method ↔ SQL links (MethodSqlLinker). Table/column/bind analysis follows in phase 2.
 */
public class SqlAnalyzer {

    private static final Set<String> STATEMENTS = Set.of("select", "insert", "update", "delete");
    private static final List<String> ANNOTATIONS = List.of("Select", "Insert", "Update", "Delete");

    public record Result(List<SqlStmtFact> statements, List<MethodSqlLink> links, Map<String, Object> stats) {
    }

    private final int includeMaxDepth;

    public SqlAnalyzer(int includeMaxDepth) {
        this.includeMaxDepth = includeMaxDepth;
    }

    public Result analyze(List<SourceFile> mapperFiles, TypeIndex types, List<MethodFact> methods,
                          List<CallFact> calls, LongSupplier ids, IssueCollector issues) {
        // 1. parse every mapper and index <sql id> fragments (they may be used across files)
        Map<SourceFile, XNode> roots = new LinkedHashMap<>();
        Map<String, XNode> fragments = new HashMap<>();
        for (SourceFile f : mapperFiles) {
            try {
                XNode root = SecureXmlReader.parse(f.content());
                if (root == null || !"mapper".equals(root.name()) || root.attr("namespace") == null) {
                    continue;
                }
                roots.put(f, root);
                String ns = root.attr("namespace").strip();
                for (XNode e : root.elements()) {
                    if ("sql".equals(e.name()) && e.attr("id") != null) {
                        fragments.put(ns + "." + e.attr("id"), e);
                    }
                }
            } catch (Exception e) {
                issues.error(ErrorCode.SQL_001, Texts.cut("매퍼 XML 오류: " + e.getMessage(), 1000), f.relPath(), null, null);
            }
        }

        // 2. statements
        DynamicSqlExpander expander = new DynamicSqlExpander(fragments, includeMaxDepth);
        Map<String, SqlStmtFact> byKey = new LinkedHashMap<>();
        int includeErrors = 0;
        for (Map.Entry<SourceFile, XNode> e : roots.entrySet()) {
            SourceFile f = e.getKey();
            String ns = e.getValue().attr("namespace").strip();
            String[] lines = f.content().split("\r?\n", -1);
            for (XNode stmt : e.getValue().elements()) {
                if (!STATEMENTS.contains(stmt.name()) || stmt.attr("id") == null) {
                    continue;
                }
                DynamicSqlExpander.Expansion x = expander.expand(stmt, ns);
                for (String err : x.includeErrors()) {
                    includeErrors++;
                    issues.warn(ErrorCode.SQL_003, Texts.cut(err, 1000), f.relPath(), stmt.beginLine(), ns + "." + stmt.attr("id"));
                }
                SqlStmtFact s = new SqlStmtFact();
                s.setSqlSource("MYBATIS_XML");
                s.setNamespace(ns);
                s.setStmtId(stmt.attr("id"));
                s.setStmtType(stmt.name().toUpperCase());
                s.setFilePath(f.relPath());
                s.setBeginLine(stmt.beginLine());
                s.setEndLine(stmt.endLine());
                s.setParameterType(Texts.cut(stmt.attr("parameterType"), 500));
                s.setResultType(Texts.cut(stmt.attr("resultType") != null ? stmt.attr("resultType") : stmt.attr("resultMap"), 500));
                s.setRawSql(slice(lines, stmt.beginLine(), stmt.endLine()));
                fill(s, x);
                if ("select".equals(stmt.name())) {
                    s.setTemplateSql(expander.template(stmt, ns));
                }
                add(byKey, s, ids, issues);
            }
        }

        // 3. mapper annotations (@Select ...), with <script> support
        for (TypeInfo t : types.all()) {
            if (!t.isMapper()) {
                continue;
            }
            for (MethodDeclaration md : t.getDeclaration().getMethods()) {
                for (AnnotationExpr a : md.getAnnotations()) {
                    if (!ANNOTATIONS.contains(Annotations.simpleName(a))) {
                        continue;
                    }
                    String text = String.join(" ", Annotations.attr(a, "value"));
                    SqlStmtFact s = new SqlStmtFact();
                    s.setSqlSource("MYBATIS_ANNOTATION");
                    s.setNamespace(t.getFqn());
                    s.setStmtId(md.getNameAsString());
                    s.setStmtType(Annotations.simpleName(a).toUpperCase());
                    s.setFilePath(t.getFilePath());
                    s.setBeginLine(md.getBegin().map(p -> p.line).orElse(0));
                    s.setEndLine(md.getEnd().map(p -> p.line).orElse(0));
                    s.setRawSql(text);
                    fill(s, annotationExpansion(text, expander, t.getFqn(), s, issues));
                    if ("SELECT".equals(s.getStmtType())) {
                        s.setTemplateSql(annotationTemplate(text, expander, t.getFqn()));
                    }
                    add(byKey, s, ids, issues);
                }
            }
        }

        // 4. method <-> SQL links
        List<MethodSqlLink> links = new ArrayList<>();
        int mapperMethods = 0;
        int linked = 0;
        for (MethodFact m : methods) {
            TypeInfo t = types.get(m.getClassFqn());
            if (t == null || !t.isMapper() || !t.isInterface()) {
                continue;
            }
            mapperMethods++;
            SqlStmtFact s = byKey.get(m.getClassFqn() + "." + m.getMethodName());
            if (s != null) {
                linked++;
                links.add(new MethodSqlLink(m.getMethodId(), s.getSqlStmtId(), "NAMESPACE_ID", "EXACT"));
            }
        }
        Set<String> seen = new java.util.HashSet<>();
        for (CallFact c : calls) {
            if (c.getCallKind() == CallKind.MAPPER && c.getSqlKeyHint() != null) {
                SqlStmtFact s = byKey.get(c.getSqlKeyHint());
                if (s != null && seen.add(c.getCallerMethodId() + ":" + s.getSqlStmtId())) {
                    links.add(new MethodSqlLink(c.getCallerMethodId(), s.getSqlStmtId(), "SQLSESSION_LITERAL", "EXACT"));
                }
            }
        }

        List<SqlStmtFact> list = new ArrayList<>(byKey.values());
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("mapperFiles", roots.size());
        stats.put("sqlStatements", list.size());
        stats.put("sqlBySource", list.stream().collect(Collectors.groupingBy(SqlStmtFact::getSqlSource, TreeMap::new, Collectors.counting())));
        stats.put("sqlByType", list.stream().collect(Collectors.groupingBy(SqlStmtFact::getStmtType, TreeMap::new, Collectors.counting())));
        stats.put("dynamicSql", list.stream().filter(SqlStmtFact::isDynamic).count());
        stats.put("dollarBindSql", list.stream().filter(SqlStmtFact::isHasDollar).count());
        stats.put("includeErrors", includeErrors);
        stats.put("mapperMethods", mapperMethods);
        stats.put("mapperMethodsLinked", linked);
        stats.put("mapperLinkRate", mapperMethods == 0 ? 100.0 : Math.round(linked * 1000.0 / mapperMethods) / 10.0);
        stats.put("methodSqlLinks", links.size());
        return new Result(list, links, stats);
    }

    private static DynamicSqlExpander.Expansion annotationExpansion(String text, DynamicSqlExpander expander,
                                                                    String ns, SqlStmtFact s, IssueCollector issues) {
        String trimmed = text.strip();
        if (trimmed.startsWith("<script>")) {
            try {
                return expander.expand(SecureXmlReader.parse(trimmed), ns);
            } catch (Exception e) {
                issues.warn(ErrorCode.SQL_001, Texts.cut("<script> 파싱 실패: " + e.getMessage(), 1000),
                        s.getFilePath(), s.getBeginLine(), ns + "." + s.getStmtId());
            }
        }
        return new DynamicSqlExpander.Expansion(DynamicSqlExpander.tidy(text), List.of(), false, List.of());
    }

    /** Template of an annotation SELECT: the &lt;script&gt; body, or the plain text as one element. */
    private static String annotationTemplate(String text, DynamicSqlExpander expander, String ns) {
        String trimmed = text.strip();
        try {
            return expander.template(SecureXmlReader.parse(trimmed.startsWith("<script>") ? trimmed
                    : "<select>" + trimmed.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;") + "</select>"), ns);
        } catch (Exception e) {
            return null;
        }
    }

    private static void fill(SqlStmtFact s, DynamicSqlExpander.Expansion x) {
        s.setSqlKey(Texts.cutBytes(s.getNamespace() + "." + s.getStmtId(), 1000));
        s.setStaticSql(x.sql());
        s.setNormalizedSql(SqlNormalizer.normalize(x.sql()));
        s.setRawHash(HashUtil.sha256Hex(s.getRawSql() == null ? "" : s.getRawSql()));
        s.setNormHash(HashUtil.sha256Hex(s.getNormalizedSql() == null ? "" : s.getNormalizedSql()));
        s.setDynamic(x.dynamic());
        s.setHasDollar(x.sql().contains("${"));
        s.setDynamicTagsJson(x.tags().isEmpty() ? null : JsonUtil.toJson(x.tags()));
    }

    private static void add(Map<String, SqlStmtFact> byKey, SqlStmtFact s, LongSupplier ids, IssueCollector issues) {
        if (byKey.containsKey(s.getSqlKey())) {
            issues.warn(ErrorCode.SQL_004, "중복 SQL_KEY, 두 번째 정의 제외", s.getFilePath(), s.getBeginLine(), s.getSqlKey());
            return;
        }
        s.setSqlStmtId(ids.getAsLong());
        byKey.put(s.getSqlKey(), s);
    }

    private static String slice(String[] lines, int begin, int end) {
        StringBuilder sb = new StringBuilder();
        for (int i = Math.max(begin, 1) - 1; i < Math.min(end, lines.length); i++) {
            sb.append(lines[i]).append('\n');
        }
        return sb.toString();
    }
}
