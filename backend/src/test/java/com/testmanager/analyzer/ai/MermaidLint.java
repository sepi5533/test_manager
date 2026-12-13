package com.testmanager.analyzer.ai;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Syntax check of the generated sequence diagrams (design 19.1): every part starts with
 * {@code sequenceDiagram}, participants are declared before use, {@code rect}/{@code end} balance,
 * messages and notes are well formed, and labels carry no statement separator or entity marker.
 * There is no Mermaid parser on the JVM in the closed network, so the grammar subset the renderer
 * emits is checked here.
 */
public final class MermaidLint {

    private static final Pattern PARTICIPANT = Pattern.compile("^(actor|participant) ([A-Za-z][A-Za-z0-9]*) as (.+)$");
    private static final Pattern MESSAGE = Pattern.compile("^([A-Za-z][A-Za-z0-9]*)(->>|-\\))([A-Za-z][A-Za-z0-9]*): (.+)$");
    private static final Pattern NOTE = Pattern.compile("^Note (over|right of) ([A-Za-z][A-Za-z0-9]*)(,([A-Za-z][A-Za-z0-9]*))?: (.+)$");
    private static final Pattern RECT = Pattern.compile("^rect (rgb\\(\\d+,\\d+,\\d+\\)|rgba\\(\\d+,\\d+,\\d+,(0|1|0?\\.\\d+)\\))$");

    private MermaidLint() {
    }

    public static List<String> check(String text) {
        List<String> errors = new ArrayList<>();
        for (String part : text.split("(?m)^%% ---- part .*$")) {
            if (part.isBlank()) {
                continue;
            }
            checkPart(part.strip(), errors);
        }
        return errors;
    }

    private static void checkPart(String part, List<String> errors) {
        String[] lines = part.split("\n");
        if (!"sequenceDiagram".equals(lines[0].strip())) {
            errors.add("first line must be sequenceDiagram: " + lines[0]);
        }
        Set<String> declared = new HashSet<>();
        int depth = 0;
        for (int i = 1; i < lines.length; i++) {
            String ln = lines[i].strip();
            if (ln.isEmpty() || ln.equals("autonumber")) {
                continue;
            }
            Matcher m;
            if ((m = PARTICIPANT.matcher(ln)).matches()) {
                declared.add(m.group(2));
                label(m.group(3), ln, errors);
            } else if ((m = MESSAGE.matcher(ln)).matches()) {
                use(m.group(1), declared, ln, errors);
                use(m.group(3), declared, ln, errors);
                label(m.group(4), ln, errors);
            } else if ((m = NOTE.matcher(ln)).matches()) {
                use(m.group(2), declared, ln, errors);
                if (m.group(4) != null) {
                    use(m.group(4), declared, ln, errors);
                }
                label(m.group(5), ln, errors);
            } else if (RECT.matcher(ln).matches()) {
                depth++;
            } else if (ln.equals("end")) {
                depth--;
                if (depth < 0) {
                    errors.add("end without rect");
                }
            } else {
                errors.add("unknown statement: " + ln);
            }
        }
        if (depth != 0) {
            errors.add("unbalanced rect/end: " + depth);
        }
    }

    private static void use(String id, Set<String> declared, String ln, List<String> errors) {
        if (!declared.contains(id)) {
            errors.add("undeclared participant " + id + " in: " + ln);
        }
    }

    private static void label(String text, String ln, List<String> errors) {
        if (text.contains(";") || text.contains("#") || text.isBlank()) {
            errors.add("bad label: " + ln);
        }
    }
}
