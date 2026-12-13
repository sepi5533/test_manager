package com.testmanager.analyzer.ai.grounding;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Masks secrets and personal data before they reach the prompt, the cache or the call log
 * (design 6.5): string literals assigned to password/secret/token/api-key names, setter arguments of
 * the same names, JDBC URL credentials, resident registration and card number shapes.
 */
public final class SecretMasker {

    public record Result(String text, int count) {
    }

    private record Rule(Pattern pattern, String replacement) {
    }

    private static final String NAMES = "(?:password|passwd|pwd|secret|token|api[_-]?key|apikey|credential|private[_-]?key)";

    private static final List<Rule> RULES = List.of(
            new Rule(Pattern.compile("(?i)(\\b\\w*" + NAMES + "\\w*\\s*[=:]\\s*)\"[^\"\\r\\n]*\""), "$1\"***\""),
            new Rule(Pattern.compile("(?i)(\\.set\\w*" + NAMES + "\\w*\\s*\\(\\s*)\"[^\"\\r\\n]*\""), "$1\"***\""),
            new Rule(Pattern.compile("(?i)(\"\\s*" + NAMES + "\\s*\"\\s*,\\s*)\"[^\"\\r\\n]*\""), "$1\"***\""),
            new Rule(Pattern.compile("(?i)(jdbc:[a-z0-9]+:(?:thin:)?)[^/@\"\\s]+/[^@\"\\s]+@"), "$1***/***@"),
            new Rule(Pattern.compile("(?i)(jdbc:[^\"\\s]*?[?;&](?:user|password)=)[^;&\"\\s]+"), "$1***"),
            new Rule(Pattern.compile("(?i)(://)[^/:@\"\\s]+:[^/@\"\\s]+@"), "$1***:***@"),
            new Rule(Pattern.compile("\\b\\d{6}-[1-4]\\d{6}\\b"), "******-*******"),
            new Rule(Pattern.compile("\\b\\d{4}-\\d{4}-\\d{4}-\\d{4}\\b"), "****-****-****-****"));

    private SecretMasker() {
    }

    public static Result mask(String text) {
        if (text == null || text.isEmpty()) {
            return new Result(text, 0);
        }
        String out = text;
        int count = 0;
        for (Rule r : RULES) {
            Matcher m = r.pattern().matcher(out);
            StringBuilder sb = new StringBuilder();
            while (m.find()) {
                count++;
                m.appendReplacement(sb, r.replacement());
            }
            m.appendTail(sb);
            out = sb.toString();
        }
        return new Result(out, count);
    }
}
