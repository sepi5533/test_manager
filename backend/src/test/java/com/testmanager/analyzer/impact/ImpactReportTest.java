package com.testmanager.analyzer.impact;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.impact.ScreenChangeDetector.ElementRow;

class ImpactReportTest {

    private static Map<String, Object> m(Object... kv) {
        Map<String, Object> out = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            out.put(String.valueOf(kv[i]), kv[i + 1]);
        }
        return out;
    }

    @Test
    void reportListsRisksChangesAndItemsByLevelAndEscapes() {
        List<Map<String, Object>> items = new ArrayList<>();
        items.add(m("DOMAIN", "BACKEND", "OBJ_TYPE", "METHOD", "IMPACT_LEVEL", "A", "CONFIDENCE", "HIGH", "OBJ_NAME", "Foo.bar(List<String>)",
                "REASON", "본문이 바뀐 메서드", "PATH_TEXT", "Foo.bar", "CAUSE_NAME", "Foo.bar", "CAUSE_COUNT", 1, "REVIEW_STATUS", "CHECKED",
                "REVIEWED_BY", "kim"));
        for (int i = 0; i < ImpactReport.MAX_LOW_ROWS + 5; i++) {
            items.add(m("DOMAIN", "FRONTEND", "OBJ_TYPE", "SCREEN", "IMPACT_LEVEL", "C", "CONFIDENCE", "LOW", "OBJ_NAME", "화면" + i,
                    "REASON", "공통 파일", "CAUSE_NAME", "ui.tsx", "CAUSE_COUNT", 3));
        }
        String html = ImpactReport.html(m("RUN_ID", 113, "PROJECT_CODE", "newcpms", "SOURCE_KIND", "BACKEND"),
                m("baseRunId", 111L, "status", "DONE", "impactStatus", "DONE"),
                List.of(m("DOMAIN", "BACKEND", "OBJ_TYPE", "CLASS", "CHANGE_TYPE", "CLASS_LEVEL", "CHANGE_ORIGIN", "SOURCE", "OBJ_NAME", "ApprovalCallback")),
                items,
                List.of(m("RISK_TYPE", "ENDPOINT_REMOVED", "SEVERITY", "HIGH", "SCREEN_NAME", "상세", "HTTP_METHOD", "{*}", "URL_TEXT", "/api/x")));
        assertThat(html).contains("RUN #113", "기준 회차 #111", "API 삭제", "클래스 수준", "Foo.bar(List&lt;String&gt;)", "확인 <small>kim</small>",
                "외 5건", "외 2건", "검토", "1 / 206건");
        assertThat(html).doesNotContain("List<String>").doesNotContain("{*} /api/x");
    }

    @Test
    void testCodeAndLongElementNamesAreRecognised() {
        assertThat(ChangeDetector.isTest("src/api/client.test.ts")).isTrue();
        assertThat(ChangeDetector.isTest("backend/src/test/java/a/FooTest.java")).isTrue();
        assertThat(ChangeDetector.isTest("e2e/login.spec.ts")).isTrue();
        assertThat(ChangeDetector.isTest("src/api/client.ts")).isFalse();
        assertThat(ChangeDetector.isTest("src/features/contest/ContestPage.tsx")).isFalse();
        ElementRow form = new ElementRow(1, 1, "FORM", "form", null, null, null, null, null,
                "요청정보 심의신청일 광고명칭 유형 선택 협회심의여부 예 아니오 사용시작일 사용종료일 대상배포지역 규격", false, null, null, null);
        assertThat(ScreenChangeDetector.elementName(form)).hasSize(41).endsWith("…");
        assertThat(ScreenChangeDetector.callText("{*}", "/api/a")).isEqualTo("/api/a");
    }
}
