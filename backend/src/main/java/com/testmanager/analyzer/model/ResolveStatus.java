package com.testmanager.analyzer.model;

/**
 * RESOLVED  : SymbolSolver resolved the call.
 * INFERRED  : resolved by the name/type fallback (PARSE-002 대체 매칭).
 * AMBIGUOUS : several candidates (overloads or implementations, PARSE-003).
 * UNRESOLVED: no candidate.
 */
public enum ResolveStatus {
    RESOLVED, INFERRED, AMBIGUOUS, UNRESOLVED
}
