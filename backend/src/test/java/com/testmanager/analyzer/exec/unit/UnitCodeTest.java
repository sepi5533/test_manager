package com.testmanager.analyzer.exec.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class UnitCodeTest {

    @Test
    void typedTextNeverBecomesCode() {
        assertThat(UnitCode.value("\"); System.exit(1); (\"")).isEqualTo("\"\\\"); System.exit(1); (\\\"\"");
        assertThat(UnitCode.value("\\u0022+x")).isEqualTo("\"\\\\u0022+x\"");
        assertThat(UnitCode.value("a\nb")).isEqualTo("\"a\\nb\"");
        assertThat(UnitCode.value(Arrays.asList((Object) null))).isEqualTo("list((Object) null)");
        assertThat(UnitCode.value(new LinkedHashMap<>(Map.of("k", List.of(1, true))))).isEqualTo("map(\"k\", list(num(\"1\"), true))");
        assertThatThrownBy(() -> UnitCode.value("x".repeat(20_000))).hasMessageContaining("너무 김");
        UnitCase bad = new UnitCase("a() {} void b", "n", "C", "m", List.of(), Map.of(), false, Map.of(), Map.of(), List.of(), List.of(), Map.of(), null);
        assertThatThrownBy(() -> UnitCode.source("T", List.of(bad))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void roundTripsThroughTheStep() {
        UnitCase c = new UnitCase("t", "이름", "a.B", "m", List.of(new UnitCase.Param("String", "x")), new LinkedHashMap<>(Map.of("x", "1")), true,
                Map.of("Dao.find", 1), Map.of("f", "v"), List.of("K"), List.of("return.id"), Map.of("kind", "MAIL", "mode", "ACCEPT"), Map.of("return", "1"));
        assertThat(UnitCase.of("t", "이름", c.target(), c.args())).isEqualTo(c);
    }
}
