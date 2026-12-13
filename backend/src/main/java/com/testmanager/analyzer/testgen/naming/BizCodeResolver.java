package com.testmanager.analyzer.testgen.naming;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Business code (BIZ_CODE) of a scenario (step4 6.1): registered rules by priority, then the code of
 * an existing scenario of the same flow key, then inference from the entry URL / class, then 'GEN'.
 */
public final class BizCodeResolver {

    public static final Pattern CODE = Pattern.compile("^[A-Z][A-Z0-9]{1,9}$");
    public static final String FALLBACK = "GEN";
    private static final Set<String> SKIP_SEGMENTS = Set.of("API", "V1", "V2", "V3", "REST", "WEB", "APP", "ADMIN", "PUBLIC",
            "INTERNAL", "EXT", "OPEN");

    /** One TB_TEST_BIZ_CODE rule. */
    public record Rule(int ruleId, String bizCode, String bizName, String matchType, String matchValue, int priority,
                       String ownerId, boolean use) {
    }

    /** Inputs of a decision. */
    public record Target(String flowKey, String urlPath, String entryClassFqn, String menuPath, String existingBizCode) {
    }

    /**
     * @param source RULE / EXISTING / INFERRED / FALLBACK (INFERRED and FALLBACK need review, W1)
     */
    public record Decision(String bizCode, String source, Integer ruleId, String ownerId) {
        public boolean needsReview() {
            return "INFERRED".equals(source) || "FALLBACK".equals(source);
        }
    }

    private BizCodeResolver() {
    }

    public static Decision resolve(Target t, List<Rule> rules) {
        if (t.existingBizCode() != null) {
            return new Decision(t.existingBizCode(), "EXISTING", null, null);
        }
        for (Rule r : rules.stream().filter(Rule::use).sorted((a, b) -> Integer.compare(a.priority(), b.priority())).toList()) {
            if (matches(r, t)) {
                return new Decision(r.bizCode(), "RULE", r.ruleId(), r.ownerId());
            }
        }
        String inferred = infer(t.urlPath(), t.entryClassFqn());
        return inferred == null ? new Decision(FALLBACK, "FALLBACK", null, null) : new Decision(inferred, "INFERRED", null, null);
    }

    static boolean matches(Rule r, Target t) {
        String v = r.matchValue();
        if (v == null || v.isBlank()) {
            return false;
        }
        return switch (r.matchType()) {
            case "URL_PREFIX" -> t.urlPath() != null && t.urlPath().startsWith(v);
            case "PACKAGE_PREFIX" -> t.entryClassFqn() != null && t.entryClassFqn().startsWith(v);
            case "MENU_PATH_PREFIX" -> t.menuPath() != null && t.menuPath().startsWith(v);
            case "FLOW_KEY" -> v.equals(t.flowKey());
            default -> false;
        };
    }

    /** First meaningful URL segment, else the entry class name without its role suffix; ≤ 10 chars. */
    public static String infer(String url, String classFqn) {
        if (url != null) {
            for (String seg : url.split("[/?#]")) {
                String s = seg.replaceAll("\\{[^}]*}", "").replaceAll("\\.(do|action|json|html?)$", "")
                        .replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
                if (s.isEmpty() || SKIP_SEGMENTS.contains(s) || !Character.isLetter(s.charAt(0))) {
                    continue;
                }
                return cut(s);
            }
        }
        if (classFqn != null) {
            String simple = classFqn.contains(".") ? classFqn.substring(classFqn.lastIndexOf('.') + 1) : classFqn;
            String s = simple.replaceAll("(RestController|Controller|Listener|Consumer|Job|Scheduler|Endpoint|Resource|Handler)$", "")
                    .replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
            if (!s.isEmpty() && Character.isLetter(s.charAt(0))) {
                return cut(s);
            }
        }
        return null;
    }

    private static String cut(String s) {
        String c = s.length() > 10 ? s.substring(0, 10) : s;
        return c.length() < 2 ? null : c;
    }
}
