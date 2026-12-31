package com.testmanager.analyzer.exec.unit;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Writes the JUnit source of unit cases. Values become Java literals only: nothing a person typed is ever code. */
final class UnitCode {

    private static final int MAX_TEXT = 15_000; // a string constant holds 65535 bytes

    private UnitCode() {
    }

    static String source(String className, List<UnitCase> cases) {
        StringBuilder b = new StringBuilder();
        b.append("package tmunit;\n\nimport static tmunit.Unit.*;\n\nimport org.junit.jupiter.api.DisplayName;\nimport org.junit.jupiter.api.Test;\n\n")
                .append("/** TestManager가 만든 테스트. 대상 시스템의 소스에는 넣지 않는다. */\nclass ").append(className).append(" {\n");
        for (UnitCase c : cases) {
            b.append("\n    @Test\n    @DisplayName(").append(value(c.name())).append(")\n    void ").append(id(c.id())).append("() throws Throwable {\n        of(")
                    .append(value(c.id())).append(", ").append(value(c.classFqn())).append(", ").append(value(c.method())).append(")");
            for (UnitCase.Param p : c.params()) {
                b.append("\n                .arg(").append(value(p.type())).append(", ").append(value(p.name())).append(", ").append(value(c.args().get(p.name()))).append(")");
            }
            if (c.emptyMocks()) {
                b.append("\n                .emptyMocks()");
            }
            call(b, "stubs", c.stubs());
            call(b, "self", c.self());
            call(b, "outside", c.outside());
            if (!c.sampleKeys().isEmpty()) {
                b.append("\n                .keys(").append(texts(c.sampleKeys())).append(")");
            }
            if (!c.ignore().isEmpty()) {
                b.append("\n                .ignore(").append(texts(c.ignore())).append(")");
            }
            if (c.expect() != null) {
                b.append("\n                .expect(").append(value(c.expect())).append(")");
            }
            b.append("\n                .run();\n    }\n");
        }
        return b.append("}\n").toString();
    }

    private static void call(StringBuilder b, String name, Map<String, Object> m) {
        if (!m.isEmpty()) {
            b.append("\n                .").append(name).append("(").append(value(m)).append(")");
        }
    }

    private static String texts(List<String> l) {
        return l.stream().map(UnitCode::value).collect(Collectors.joining(", "));
    }

    private static String id(String s) {
        if (!s.matches("[A-Za-z_][A-Za-z0-9_]*")) {
            throw new IllegalArgumentException("테스트 메서드 이름으로 쓸 수 없음: " + s);
        }
        return s;
    }

    static String value(Object o) {
        if (o == null) {
            return "null";
        }
        if (o instanceof Boolean) {
            return o.toString();
        }
        if (o instanceof Number) {
            return "num(\"" + o + "\")";
        }
        if (o instanceof Map<?, ?> m) {
            return m.entrySet().stream().map(e -> value(String.valueOf(e.getKey())) + ", " + value(e.getValue())).collect(Collectors.joining(", ", "map(", ")"));
        }
        if (o instanceof List<?> l) {
            // list(null) would be a null array, not a list with null in it
            return l.size() == 1 && l.get(0) == null ? "list((Object) null)" : l.stream().map(UnitCode::value).collect(Collectors.joining(", ", "list(", ")"));
        }
        String s = o.toString();
        if (s.length() > MAX_TEXT) {
            throw new IllegalArgumentException("값이 너무 김: " + s.length() + "자 (최대 " + MAX_TEXT + "자)");
        }
        StringBuilder b = new StringBuilder("\"");
        for (char ch : s.toCharArray()) {
            switch (ch) {
                case '"', '\\' -> b.append('\\').append(ch);
                case '\n' -> b.append("\\n");
                case '\r' -> b.append("\\r");
                case '\t' -> b.append("\\t");
                default -> {
                    if (ch < ' ' || Character.isSurrogate(ch) || ch == '\u2028' || ch == '\u2029') {
                        b.append("\\u").append(String.format("%04x", (int) ch));
                    } else {
                        b.append(ch);
                    }
                }
            }
        }
        return b.append('"').toString();
    }
}
