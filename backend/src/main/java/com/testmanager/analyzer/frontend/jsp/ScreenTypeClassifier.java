package com.testmanager.analyzer.frontend.jsp;

import java.util.List;
import java.util.Map;

import org.jsoup.nodes.Document;

/**
 * Screen type of design 5.3: NAME_SUFFIX first (longest matching suffix, Inc* prefix → I), then
 * CONTENT (list table with paging → L, input form with a save button → R, read-only table → V).
 * OPEN_CALL (only opened as a popup / only included) and MANUAL are applied while linking.
 */
public final class ScreenTypeClassifier {

    /** Type and the rule that decided it. */
    public record Decision(String type, String rule) {
    }

    private ScreenTypeClassifier() {
    }

    public static Decision byName(String fileName, Map<String, List<String>> suffixes) {
        if (fileName.matches("^(Inc|inc)[A-Z_].*") || fileName.toLowerCase().endsWith("_inc")) {
            return new Decision("I", "NAME_SUFFIX");
        }
        String best = null;
        int bestLen = 0;
        for (Map.Entry<String, List<String>> e : suffixes.entrySet()) {
            for (String s : e.getValue()) {
                if (fileName.endsWith(s) && s.length() > bestLen) {
                    best = e.getKey();
                    bestLen = s.length();
                }
            }
        }
        return best == null ? null : new Decision(best, "NAME_SUFFIX");
    }

    public static Decision byContent(Document doc) {
        if (doc == null) {
            return null;
        }
        boolean paging = !doc.select("[class*=paging], [class*=pagination], [id*=paging]").isEmpty();
        boolean listTable = !doc.select("table[class*=list], table[class*=grid], table thead").isEmpty();
        if (paging && listTable) {
            return new Decision("L", "CONTENT");
        }
        boolean inputs = !doc.select("input[type=text], input:not([type]), textarea, select").isEmpty()
                || !doc.getElementsByTag("form:input").isEmpty();
        boolean save = doc.select("button, a, input[type=button], input[type=submit]").stream()
                .anyMatch(e -> e.text().matches(".*(저장|등록|수정|확인|Save).*") || e.attr("value").matches(".*(저장|등록|수정).*")
                        || e.id().toLowerCase().contains("save"));
        if (inputs && save) {
            return new Decision("R", "CONTENT");
        }
        if (!doc.select("table th + td").isEmpty()) {
            return new Decision("V", "CONTENT");
        }
        return null;
    }
}
