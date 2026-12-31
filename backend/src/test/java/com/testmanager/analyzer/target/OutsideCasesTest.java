package com.testmanager.analyzer.target;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.exec.unit.UnitCase;

class OutsideCasesTest {

    @Test
    void readsWhichCodesAnInputIsComparedWith() {
        assertThat(OutsideCases.codes("""
                String channel = text(log, "sendCd");
                if (channel.equals("A_1")) {} else if ("A_2".equals(channel)) {}
                boolean html = "B_1".equals(text(log, "bodyCd")); row.get("useAt").equals("Y"); if (type.equals("C")) {} other.equals("D");
                """, List.of(new UnitCase.Param("String", "type"))))
                .isEqualTo(Map.of("sendCd", Set.of("A_1", "A_2"), "bodyCd", Set.of("B_1"), "useAt", Set.of("Y"), "type", Set.of("C")));
    }

    @Test
    void findsTheExceptionsAClassHandles() {
        assertThat(OutsideCases.caught("import a.b.Dup; import java.io.IOException; try {} catch (Dup e) {} catch (IOException e) {} catch (Exception e) {} catch (final x.y.Late e) {}"))
                .containsExactly("a.b.Dup", "x.y.Late");
    }
}
