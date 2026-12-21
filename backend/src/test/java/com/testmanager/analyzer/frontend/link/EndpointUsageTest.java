package com.testmanager.analyzer.frontend.link;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class EndpointUsageTest {

    private static ScreenLinkAnalyzer.Link unlinked(long id, String url) {
        return new ScreenLinkAnalyzer.Link(id, url, ScreenLinkAnalyzer.UNLINKED, 0, 0, null, null, List.of());
    }

    @Test
    void usedByCandidateCallOrUrlStringElseGuessedUnused() {
        List<ScreenLinkAnalyzer.Link> links = List.of(
                unlinked(1, "/api/v1/docs/{id}/files"),             // candidate of an ambiguous call
                unlinked(2, "/api/v1/docs/{id}/entries/{entry}"),   // call with an unknown part
                unlinked(3, "/api/v1/files/export"),                // download link string
                unlinked(4, "/api/v1/notes/{scope:a|b}/detail"),    // string glued after three fixed segments
                unlinked(5, "/api/v1/auth/page-unit"),              // nothing: unused
                unlinked(6, "/api/v1/other/list"),                  // "/api/v1{*}" never vouches for everything
                new ScreenLinkAnalyzer.Link(7, "/api/v1/zzz", ScreenLinkAnalyzer.LINKED, 1, 0, null, null, List.of()));
        List<EndpointUsage.CallRef> calls = List.of(
                new EndpointUsage.CallRef("/api/v1/docs/{*}", "AMBIGUOUS", "[{\"methodId\":1,\"methodKey\":\"A#a()\"},{\"methodId\":9}]"),
                new EndpointUsage.CallRef("/api/v1/docs/{*}/entries/{*}", "NO_HANDLER", null),
                new EndpointUsage.CallRef("{*}", "UNRESOLVED", null));
        List<EndpointUsage.UrlRef> refs = List.of(
                new EndpointUsage.UrlRef("/api/v1/files/export", "src/api.ts", 12),
                new EndpointUsage.UrlRef("/api/v1/notes/a{*}", "src/api.ts", 20),
                new EndpointUsage.UrlRef("/api/v1{*}", "src/api.ts", 30));
        Map<Long, EndpointUsage.Verdict> v = EndpointUsage.judge(links, calls, refs, Map.of(5L, "화면 소스 어디에도 'page-unit' 없음"));

        assertThat(v.get(1L).usageNote()).startsWith("모호한 화면 호출의 후보");
        assertThat(v.get(2L).usageNote()).startsWith("주소 일부를 알 수 없는 화면 호출");
        assertThat(v.get(3L).usageNote()).contains("src/api.ts:12");
        assertThat(v.get(4L).usageNote()).contains("/api/v1/notes/a{*}");
        assertThat(v.get(5L).unusedHint()).contains("어디에도").contains("'page-unit'");
        assertThat(v.get(6L).unusedHint()).isNotNull();
        assertThat(v).doesNotContainKey(7L);
    }

    @Test
    void withoutUrlStringsOnlyTheWordRuleGuesses() {
        Map<Long, EndpointUsage.Verdict> v = EndpointUsage.judge(List.of(unlinked(1, "/a/b/c"), unlinked(2, "/a/b/d")), List.of(), List.of(),
                Map.of(2L, "화면 소스 어디에도 'd' 없음"));
        assertThat(v).doesNotContainKey(1L);
        assertThat(v.get(2L).unusedHint()).isEqualTo("화면 소스 어디에도 'd' 없음");
    }
}
