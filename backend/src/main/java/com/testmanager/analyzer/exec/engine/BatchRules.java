package com.testmanager.analyzer.exec.engine;

import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.testmanager.analyzer.config.AnalyzerProperties;

/** How the batches of a system are run and compared: the target.* rules, read once per execution. */
public record BatchRules(String method, String url, String successPath, String successValue, String messagePath, List<String> sideTables,
                         String checkMethod, String checkUrl, String checkText, List<String> blockedSchemas, String mailMode,
                         Predicate<String> masked, int maxRows) {

    private static final Pattern REQUEST = Pattern.compile("^\\s*(GET|POST|PUT|PATCH)\\s+(\\S+)\\s*$", Pattern.CASE_INSENSITIVE);

    public static BatchRules of(AnalyzerProperties.Target t) {
        Matcher m = REQUEST.matcher(nz(t.getBatchRequest()));
        boolean run = m.matches();
        String[] ok = nz(t.getBatchSuccess()).split("=", 2);
        String[] check = nz(t.getEnvironmentCheck()).split("=>", 2);
        Matcher c = REQUEST.matcher(check[0]);
        boolean checked = check.length == 2 && !check[1].isBlank() && c.matches();
        return new BatchRules(run ? m.group(1).toUpperCase() : null, run ? m.group(2) : null, ok.length == 2 ? ok[0].strip() : null,
                ok.length == 2 ? ok[1].strip() : null, nz(t.getBatchMessage()).strip(), t.getBatchSideTables(),
                checked ? c.group(1).toUpperCase() : null, checked ? c.group(2) : null, checked ? check[1].strip() : null,
                t.getBlockedSchemas(), nz(t.getMailMode()).isBlank() ? "UNKNOWN" : t.getMailMode().strip().toUpperCase(),
                DbSnapshot.globs(t.getMaskColumns()), Math.max(1, t.getDiffMaxRows()));
    }

    /** An environment check is written but cannot be read: running without it would drop a safety check silently. */
    public static boolean brokenCheck(AnalyzerProperties.Target t) {
        return !nz(t.getEnvironmentCheck()).isBlank() && of(t).checkUrl() == null;
    }

    public boolean runnable() {
        return url != null;
    }

    boolean blocked(String schema) {
        return schema != null && blockedSchemas.stream().anyMatch(s -> s.strip().equalsIgnoreCase(schema.strip()));
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
