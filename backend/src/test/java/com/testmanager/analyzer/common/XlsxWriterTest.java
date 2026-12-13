package com.testmanager.analyzer.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.Test;

class XlsxWriterTest {

    @Test
    void writesValidPackageWithEscapedText() throws Exception {
        byte[] b = new XlsxWriter()
                .sheet("테스트 시나리오", List.of("ID", "이름"), List.of(List.of("S1", "a<b & \"c\"")), new int[] {10, 30})
                .sheet("RTM", List.of("REQ"), List.of(), null)
                .toBytes();
        Map<String, String> parts = new HashMap<>();
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(b))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                parts.put(e.getName(), new String(z.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        assertThat(parts).containsKeys("[Content_Types].xml", "xl/workbook.xml", "xl/worksheets/sheet1.xml", "xl/worksheets/sheet2.xml");
        assertThat(parts.get("xl/workbook.xml")).contains("테스트 시나리오", "RTM");
        assertThat(parts.get("xl/worksheets/sheet1.xml")).contains("a&lt;b &amp;").doesNotContain("a<b");
        assertThat(XlsxWriter.col(0)).isEqualTo("A");
        assertThat(XlsxWriter.col(27)).isEqualTo("AB");
    }
}
