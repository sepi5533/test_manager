package com.testmanager.analyzer.exec.engine;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class ApiExpectTest {

    private static final ApiExpect.Rules RULES = new ApiExpect.Rules("success", "true", DbSnapshot.globs(List.of("*USER_NM*", "*EMAIL*")));

    private static HttpTarget.Response r(int status, String body) {
        return new HttpTarget.Response(status, "http://x/a", null, Map.of("content-type", List.of("application/json")), body, 1);
    }

    private static String judge(String outcome, int status, String body) {
        return ApiExpect.judge(outcome, r(status, body), false, RULES, List.of()).status();
    }

    @Test
    void aServerErrorNeverPasses() {
        for (String o : List.of("OK", "REFUSED", "NO_LOGIN", "NOT_FOUND", "NO_ERROR")) {
            assertThat(judge(o, 500, "{}")).isEqualTo("FAIL");
        }
    }

    @Test
    void aNormalAnswerNeedsData() {
        assertThat(judge("OK", 200, "{\"success\":true,\"data\":{\"id\":1}}")).isEqualTo("PASS");
        assertThat(judge("OK", 200, "{\"success\":true,\"data\":{\"items\":[],\"total\":0,\"page\":1}}")).isEqualTo("WAIT");
        assertThat(judge("OK", 200, "{\"success\":true,\"data\":[]}")).isEqualTo("WAIT");
        assertThat(judge("OK", 200, "{\"success\":false,\"error\":{\"message\":\"안 됨\"}}")).isEqualTo("FAIL");
        assertThat(judge("OK", 404, "{}")).isEqualTo("FAIL");
        assertThat(judge("OK", 200, "PK..xlsx")).isEqualTo("PASS"); // a file
    }

    @Test
    void refusalMissingDataAndLogin() {
        assertThat(judge("REFUSED", 400, "{}")).isEqualTo("PASS");
        assertThat(judge("REFUSED", 200, "{\"success\":false}")).isEqualTo("PASS");
        assertThat(judge("REFUSED", 200, "{\"success\":true,\"data\":[1]}")).isEqualTo("FAIL");
        assertThat(judge("NOT_FOUND", 404, "{}")).isEqualTo("PASS");
        assertThat(judge("NOT_FOUND", 200, "{\"success\":true}")).isEqualTo("PASS");
        assertThat(judge("NOT_FOUND", 200, "{\"success\":true,\"data\":{\"id\":1}}")).isEqualTo("WAIT");
        assertThat(judge("NO_LOGIN", 401, "{}")).isEqualTo("PASS");
        assertThat(judge("NO_LOGIN", 200, "{\"success\":true,\"data\":[1]}")).isEqualTo("FAIL");
        assertThat(judge("NO_ERROR", 400, "{}")).isEqualTo("PASS");
    }

    @Test
    void anAccountThatMayNotLookDecidesNothing() {
        assertThat(judge("OK", 403, "{}")).isEqualTo("BLOCK");
        assertThat(judge("NOT_FOUND", 403, "{}")).isEqualTo("BLOCK"); // the refusal says nothing about the key
        assertThat(judge("REFUSED", 401, "{}")).isEqualTo("BLOCK");
    }

    @Test
    void fillsUrls() {
        assertThat(ApiExpect.firstUrl("/a/{n:\\d{1,3}}/x,/b")).isEqualTo("/a/{n:\\d{1,3}}/x");
        assertThat(ApiExpect.variables("/a/{scope:x|y}/{id}")).containsEntry("scope", "x|y").containsEntry("id", null);
        Map<String, Object> p = new LinkedHashMap<>(Map.of("scope", "x", "id", "가 /", "page", 1));
        assertThat(ApiExpect.fill("/a/{scope:x|y}/{id}", p)).isEqualTo("/a/x/%EA%B0%80%20%2F");
        assertThat(p).containsOnlyKeys("page");
    }

    @Test
    void hidesNamedFieldsAndFiles() {
        assertThat(ApiExpect.body(r(200, "{\"data\":[{\"userNm\":\"김철수\",\"email\":\"a@b\",\"id\":\"1\"}]}"), RULES, 1000)).contains("\"id\":\"1\"")
                .doesNotContain("김철수").doesNotContain("a@b");
        assertThat(ApiExpect.body(new HttpTarget.Response(200, "u", null, Map.of("content-type", List.of("application/pdf")), "%PDF", 1), RULES, 100))
                .isEqualTo("(파일 응답: application/pdf)");
    }
}
