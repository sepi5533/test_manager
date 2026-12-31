package com.testmanager.analyzer.exec.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PageEvidenceTest {

    @Test
    void pageNamesTheOriginalByItsHashAndEscapesText(@TempDir Path dir) throws IOException {
        Map<String, Object> result = new LinkedHashMap<>(Map.of("resultId", "R1", "tcId", "T1", "tcName", "<b>x</b>", "execStatus", "PASS",
                "specJson", "{\"steps\":[{\"seq\":1,\"desc\":\"배치 실행\",\"expected\":\"성공\"}]}"));
        Map<String, Object> step = Map.of("stepSeq", 1L, "actionKind", "BATCH_RUN", "status", "PASS", "message", "HTTP 200", "executedBy", "AUTO",
                "requestJson", "{\"method\":\"POST\",\"url\":\"/run\",\"params\":{\"jobDate\":\"2026-11-30\"},\"mode\":\"ONCE\"}",
                "responseJson", "{\"runs\":[{\"no\":1,\"status\":200,\"message\":\"CREATED\",\"elapsedMs\":5}]}");
        Map<String, Object> diff = Map.of("runNo", 1L, "tableName", "PLAN", "tableRole", "WRITE", "beforeCnt", 1L, "afterCnt", 2L, "insCnt", 1L,
                "updCnt", 1L, "delCnt", 0L, "rowsJson",
                "{\"inserted\":[{\"ID\":\"P1\",\"USER_NM\":\"****\"}],\"updated\":[{\"key\":{\"ID\":\"P0\"},\"before\":{\"ST\":\"A\"},\"after\":{\"ST\":null}}]}");
        String name = PageEvidence.write(dir, result, List.of(step), List.of(diff));
        String html = Files.readString(dir.resolve(name + ".html"));
        assertThat(html).contains(PageEvidence.sha256(Files.readAllBytes(dir.resolve(name + ".json")))).contains("&lt;b&gt;x&lt;/b&gt;")
                .contains("2026-11-30").contains("ID=P1, USER_NM=****").contains("ST: A → ").contains("한 번 실행").doesNotContain("<b>x</b>");
        assertThat(name).isEqualTo("batch_result");
    }

    @Test
    void showsTheRequestAndTheAnswerOfAnApi(@TempDir Path dir) throws IOException {
        Map<String, Object> step = Map.of("stepSeq", 1L, "actionKind", "API_CALL", "status", "PASS", "message", "HTTP 200", "executedBy", "AUTO",
                "requestJson", "{\"method\":\"GET\",\"url\":\"http://x/a?id=1\",\"params\":{\"id\":\"1\"},\"login\":\"로그인하지 않음\"}",
                "responseJson", "{\"status\":200,\"rowCount\":3,\"elapsedMs\":5,\"contentType\":\"application/json\",\"bodyHead\":\"<i>\"}");
        String name = PageEvidence.write(dir, Map.of("resultId", "R2", "tcId", "T2", "execStatus", "PASS"), List.of(step), List.of());
        assertThat(name).isEqualTo("api_result");
        assertThat(Files.readString(dir.resolve("api_result.html"))).contains("API 실행 결과").contains("GET http://x/a?id=1").contains("3건")
                .contains("로그인하지 않음").contains("&lt;i&gt;");
    }
}
