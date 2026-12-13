package com.testmanager.analyzer.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.common.ErrorCode;

/**
 * Collects issues of one stage. Every issue is counted, but at most {@code maxPerCode}
 * rows per code are kept so a project with thousands of unresolved calls does not flood the table.
 */
public class IssueCollector {

    private final String stage;
    private final int maxPerCode;
    private final List<IssueFact> issues = new ArrayList<>();
    private final Map<String, Integer> counts = new LinkedHashMap<>();

    public IssueCollector(String stage, int maxPerCode) {
        this.stage = stage;
        this.maxPerCode = maxPerCode;
    }

    public synchronized void add(String severity, ErrorCode code, String message,
                                 String filePath, Integer lineNo, String targetKey) {
        int n = counts.merge(code.code(), 1, Integer::sum);
        if (n <= maxPerCode) {
            issues.add(IssueFact.of(stage, severity, code, message, filePath, lineNo, targetKey));
        }
    }

    public void error(ErrorCode code, String message, String filePath, Integer lineNo, String targetKey) {
        add("ERROR", code, message, filePath, lineNo, targetKey);
    }

    public void warn(ErrorCode code, String message, String filePath, Integer lineNo, String targetKey) {
        add("WARN", code, message, filePath, lineNo, targetKey);
    }

    public void info(ErrorCode code, String message, String filePath, Integer lineNo, String targetKey) {
        add("INFO", code, message, filePath, lineNo, targetKey);
    }

    public String stage() {
        return stage;
    }

    public List<IssueFact> issues() {
        return issues;
    }

    /** Total issues per code, including the ones not kept. */
    public Map<String, Integer> counts() {
        return counts;
    }
}
