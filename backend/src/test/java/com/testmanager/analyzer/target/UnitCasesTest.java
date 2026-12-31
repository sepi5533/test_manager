package com.testmanager.analyzer.target;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.testmanager.analyzer.exec.unit.UnitCase;

class UnitCasesTest {

    private static UnitCase.Param p(String type, String name) {
        return new UnitCase.Param(type, name);
    }

    @Test
    void datesLimitsAndKeys() {
        List<UnitCases.Draft> d = UnitCases.of("a.Checks", "compactDate", List.of(p("String", "value"), p("String", "field"), p("String", "message")),
                "static String compactDate(..) { value.matches(\"[0-9]{4}-[0-9]{2}-[0-9]{2}\") }", false);
        assertThat(d).extracting(UnitCases.Draft::key).containsExactly("NORMAL", "BAD_DATE:value", "OTHER_FORM:value", "EMPTY:value", "NULL:value");
        assertThat(d.get(0).call().args()).containsEntry("value", "2026-12-31").containsEntry("message", "TM");

        d = UnitCases.of("a.Checks", "size", List.of(p("String", "value"), p("int", "limit"), p("boolean", "required")), "value.getBytes(UTF_8).length > limit", false);
        assertThat(d).extracting(UnitCases.Draft::key).contains("AT_LIMIT:value", "OVER_LIMIT:value", "KOREAN:value", "FALSE:required").doesNotContain("ZERO:limit");
        assertThat((String) d.stream().filter(x -> x.key().equals("KOREAN:value")).findFirst().orElseThrow().call().args().get("value")).hasSize(4);

        d = UnitCases.of("a.SortSpec", "validate", List.of(p("String", "field"), p("String", "direction")), "if (!field.isEmpty() && !fields.contains(field))", true);
        assertThat(d).extracting(UnitCases.Draft::key).contains("OTHER:field", "NULL:field", "OTHER:direction");

        d = UnitCases.of("a.Rows", "integer", List.of(p("Map<String, Object>", "row"), p("String", "key")), "", false);
        assertThat(d).extracting(UnitCases.Draft::key).contains("NULL_VALUE:row", "TEXT_VALUE:row", "NO_KEY:key");
    }

    @Test
    void servicesGetAnEmptyVariantAndTheColumnsOfTheSource() {
        List<UnitCases.Draft> d = UnitCases.of("a.Files", "list", List.of(p("String", "group"), p("List<MultipartFile>", "files")), "text(row, \"FILE_ID\") + \"abc\"", true);
        assertThat(d.get(1).call().emptyMocks()).isTrue();
        assertThat(d.get(0).call().sampleKeys()).containsExactly("FILE_ID");
        assertThat(d.get(0).call().args().get("files")).isEqualTo(Map.of("$sample", true));
        assertThat(d.size()).isLessThanOrEqualTo(UnitCases.MAX);
    }

    @Test
    void valuesThatChangeBetweenTwoRunsAreLeftOut() {
        List<String> out = new ArrayList<>();
        UnitTestService.unstable("", Map.of("return", Map.of("id", "x1", "n", 1), "calls", List.of("a", "b1")), Map.of("return", Map.of("id", "x2", "n", 1), "calls", List.of("a", "b2")), out);
        assertThat(out).containsExactlyInAnyOrder("return.id", "calls[1]");
    }

    @Test
    void findsTestsTheTargetAlreadyHas(@TempDir Path dir) throws Exception {
        Path t = Files.createDirectories(dir.resolve("src/test/java/a"));
        Files.writeString(t.resolve("ATest.java"), "Checks.size(\"a\", 1);");
        Files.writeString(t.resolve("BTest.java"), "Checks c; c.size(1);");
        Files.writeString(t.resolve("CTest.java"), "list.size();");
        assertThat(UnitTestService.existing(dir, "Checks", "size")).extracting(m -> m.get("file") + ":" + m.get("direct")).containsExactly("a/ATest.java:true", "a/BTest.java:false");
    }
}
