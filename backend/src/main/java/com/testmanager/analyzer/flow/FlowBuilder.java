package com.testmanager.analyzer.flow;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.LongSupplier;
import java.util.regex.Pattern;

import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.common.HashUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.model.CallFact;
import com.testmanager.analyzer.model.CallKind;
import com.testmanager.analyzer.model.FlowFact;
import com.testmanager.analyzer.model.FlowStep;
import com.testmanager.analyzer.model.IssueCollector;
import com.testmanager.analyzer.model.MethodFact;
import com.testmanager.analyzer.model.MethodSqlLink;
import com.testmanager.analyzer.model.ResolveStatus;
import com.testmanager.analyzer.model.SqlStmtFact;

/**
 * Call graph + per-entry DFS flattening (design 4.4). STEP_SEQ follows visit order; a method that
 * is already on the current path is cut (CYCLE_CUT); depth and step limits are enforced. Boundary
 * calls (MAPPER/JPA_REPO/JDBC/HTTP/MQ_SEND) end the branch; library, accessor and excluded calls
 * are left out.
 */
public class FlowBuilder {

    public record Settings(int maxDepth, int maxStepsPerFlow, List<String> excludePatterns) {
    }

    private final Settings settings;
    private final List<Pattern> excludes;
    private final Map<Long, MethodFact> methods = new HashMap<>();
    private final Map<Long, List<CallFact>> callsByCaller = new HashMap<>();
    private final Map<Long, SqlStmtFact> sqlByMethod = new HashMap<>();
    private final Map<String, SqlStmtFact> sqlByKey = new HashMap<>();
    private final LongSupplier ids;
    private final IssueCollector issues;

    public FlowBuilder(Settings settings, Collection<MethodFact> methodList, Collection<CallFact> calls,
                       Collection<SqlStmtFact> sqls, Collection<MethodSqlLink> links, LongSupplier ids,
                       IssueCollector issues) {
        this.settings = settings;
        this.excludes = settings.excludePatterns().stream().map(Texts::globToRegex).toList();
        this.ids = ids;
        this.issues = issues;
        methodList.forEach(m -> methods.put(m.getMethodId(), m));
        for (CallFact c : calls) {
            callsByCaller.computeIfAbsent(c.getCallerMethodId(), k -> new ArrayList<>()).add(c);
        }
        Map<Long, SqlStmtFact> sqlById = new HashMap<>();
        for (SqlStmtFact s : sqls) {
            sqlById.put(s.getSqlStmtId(), s);
            sqlByKey.put(s.getSqlKey(), s);
        }
        for (MethodSqlLink l : links) {
            if ("NAMESPACE_ID".equals(l.mapRule())) {
                sqlByMethod.put(l.methodId(), sqlById.get(l.sqlStmtId()));
            }
        }
    }

    public List<FlowFact> buildAll() {
        List<FlowFact> flows = new ArrayList<>();
        for (MethodFact m : methods.values()) {
            if (m.getEntryType() != null && !m.isAbstractMethod()) {
                flows.add(build(m));
            }
        }
        flows.sort((a, b) -> a.getFlowKey().compareTo(b.getFlowKey()));
        return flows;
    }

    public FlowFact build(MethodFact entry) {
        FlowFact f = new FlowFact();
        f.setFlowId(ids.getAsLong());
        f.setFlowKey(entry.getMethodKey());
        f.setFlowKeyHash(HashUtil.sha256Hex(entry.getMethodKey()));
        f.setEntryMethodId(entry.getMethodId());
        f.setEntryType(entry.getEntryType().name());
        f.setHttpMethod(entry.getHttpMethod());
        f.setUrlPath(entry.getUrlPath());
        f.setEntryDetail(entry.getEntryDetail());

        FlowStep root = methodStep(f, entry, null, null, 0, "ENTRY", ResolveStatus.RESOLVED.name());
        Set<Long> path = new HashSet<>();
        path.add(entry.getMethodId());
        dfs(f, entry, root.getStepSeq(), 0, path);

        for (FlowStep s : f.getSteps()) {
            f.setMaxDepth(Math.max(f.getMaxDepth(), s.getCallDepth()));
            f.setDbStepCount(f.getDbStepCount() + (s.isDbAccess() ? 1 : 0));
            f.setExtIfCount(f.getExtIfCount() + (s.isExtIf() ? 1 : 0));
            f.setVerifyPointCount(f.getVerifyPointCount() + (s.isVerifyPoint() ? 1 : 0));
            f.setCycleCutCount(f.getCycleCutCount() + ("CYCLE_CUT".equals(s.getCutReason()) ? 1 : 0));
            f.setUnresolvedCount(f.getUnresolvedCount()
                    + (ResolveStatus.UNRESOLVED.name().equals(s.getResolveStatus())
                    || ResolveStatus.AMBIGUOUS.name().equals(s.getResolveStatus()) ? 1 : 0));
        }
        if (f.isTruncated()) {
            issues.warn(ErrorCode.FLOW_001, "흐름 단계 상한(" + settings.maxStepsPerFlow() + ") 초과로 잘림",
                    entry.getFilePath(), entry.getBeginLine(), entry.getMethodKey());
        }
        return f;
    }

    private void dfs(FlowFact f, MethodFact method, int parentSeq, int depth, Set<Long> path) {
        for (CallFact c : callsByCaller.getOrDefault(method.getMethodId(), List.of())) {
            if (f.getSteps().size() >= settings.maxStepsPerFlow()) {
                f.setTruncated(true);
                return;
            }
            CallKind kind = c.getCallKind();
            if (kind == CallKind.ACCESSOR || kind == CallKind.EXTERNAL || excluded(c)) {
                continue;
            }
            MethodFact callee = c.getCalleeMethodId() == null ? null : methods.get(c.getCalleeMethodId());
            String status = c.getResolveStatus().name();
            if (kind.isBoundary()) {
                FlowStep s = callee != null
                        ? methodStep(f, callee, c, parentSeq, depth + 1, kind.name(), status)
                        : callStep(f, c, parentSeq, depth + 1, kind.name(), status);
                boundary(s, c, callee, kind);
                continue;
            }
            if (kind == CallKind.UNKNOWN || callee == null) {
                // unresolved or ambiguous: keep as a warning step so a reviewer can complete it
                if (c.getResolveStatus() == ResolveStatus.AMBIGUOUS
                        || (c.getResolveStatus() == ResolveStatus.UNRESOLVED && kind != CallKind.UNKNOWN)) {
                    callStep(f, c, parentSeq, depth + 1, kind.name(), status);
                }
                continue;
            }
            FlowStep s = methodStep(f, callee, c, parentSeq, depth + 1, kind.name(), status);
            if (path.contains(callee.getMethodId())) {
                s.setCutReason("CYCLE_CUT");
                continue;
            }
            if (depth + 1 >= settings.maxDepth()) {
                if (!callsByCaller.getOrDefault(callee.getMethodId(), List.of()).isEmpty()) {
                    s.setCutReason("MAX_DEPTH");
                }
                continue;
            }
            if (c.getResolveStatus() == ResolveStatus.AMBIGUOUS) {
                continue; // interface method with several implementations: not expanded
            }
            path.add(callee.getMethodId());
            dfs(f, callee, s.getStepSeq(), depth + 1, path);
            path.remove(callee.getMethodId());
        }
    }

    private void boundary(FlowStep s, CallFact c, MethodFact callee, CallKind kind) {
        s.setDbAccess(kind.isDbAccess());
        s.setExtIf(kind.isExternalInterface());
        SqlStmtFact sql = callee != null ? sqlByMethod.get(callee.getMethodId())
                : c.getSqlKeyHint() != null ? sqlByKey.get(c.getSqlKeyHint()) : null;
        if (sql != null) {
            s.setSqlStmtId(sql.getSqlStmtId());
            s.setSqlKey(sql.getSqlKey());
        }
        String name = c.getCalleeName().toLowerCase();
        String reason = null;
        if (kind.isExternalInterface()) {
            reason = "EXT_IF";
        } else if (sql != null && !"SELECT".equals(sql.getStmtType())) {
            reason = "DML_" + sql.getStmtType();
        } else if (sql == null && kind == CallKind.JDBC && (name.startsWith("update") || name.startsWith("batchupdate")
                || name.equals("execute"))) {
            reason = "DML_JDBC";
        } else if (sql == null && name.matches("^(insert|update|delete|save|merge|modify|remove|register).*")) {
            reason = "DML_NAME";
        }
        if (reason != null) {
            s.setVerifyPoint(true);
            s.setVerifyReason(reason);
        }
    }

    private boolean excluded(CallFact c) {
        String key = c.getCalleeKey();
        return key != null && excludes.stream().anyMatch(p -> p.matcher(key).matches());
    }

    private FlowStep methodStep(FlowFact f, MethodFact m, CallFact c, Integer parentSeq, int depth,
                                String kind, String status) {
        FlowStep s = newStep(f, parentSeq, depth, kind, status, c);
        s.setMethodId(m.getMethodId());
        s.setStepKey(m.getMethodKey());
        s.setStepName(Texts.cut(m.shortName(), 500));
        s.setStepType("ENTRY".equals(kind) ? StepClassifier.classify(m, null) : StepClassifier.classify(m, c.getCallKind()));
        return s;
    }

    private FlowStep callStep(FlowFact f, CallFact c, Integer parentSeq, int depth, String kind, String status) {
        FlowStep s = newStep(f, parentSeq, depth, kind, status, c);
        s.setStepKey(c.getCalleeKey());
        String type = c.getScopeType() == null ? "?" : Texts.simpleName(c.getScopeType());
        s.setStepName(Texts.cut(type + "#" + c.getCalleeName(), 500));
        s.setStepType(StepClassifier.classify(null, c.getCallKind()));
        return s;
    }

    private static FlowStep newStep(FlowFact f, Integer parentSeq, int depth, String kind, String status, CallFact c) {
        FlowStep s = new FlowStep();
        s.setFlowId(f.getFlowId());
        s.setStepSeq(f.getSteps().size() + 1);
        s.setParentStepSeq(parentSeq);
        s.setCallDepth(depth);
        s.setCallId(c == null ? null : c.getCallId());
        s.setCallKind(kind);
        s.setResolveStatus(status);
        f.getSteps().add(s);
        return s;
    }
}
