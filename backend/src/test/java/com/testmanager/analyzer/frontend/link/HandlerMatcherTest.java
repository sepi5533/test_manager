package com.testmanager.analyzer.frontend.link;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.model.MethodFact;

class HandlerMatcherTest {

    private static MethodFact handler(long id, String http, String url) {
        MethodFact m = new MethodFact();
        m.setMethodId(id);
        m.setHttpMethod(http);
        m.setUrlPath(url);
        return m;
    }

    @Test
    void knownMethodPicksOneOfTheHandlersOfAUrl() {
        HandlerMatcher m = new HandlerMatcher(List.of(handler(1, "GET", "/api/items"), handler(2, "POST", "/api/items")), null);
        assertThat(m.match("/api/items", "POST")).extracting(HandlerMatcher.Match::status, HandlerMatcher.Match::methodId, HandlerMatcher.Match::confidence)
                .containsExactly("MATCHED", 2L, "HIGH");
        assertThat(m.match("/api/items", "{*}").status()).isEqualTo("AMBIGUOUS");
    }

    @Test
    void aUrlThatFitsNearlyEveryHandlerIsUnresolved() {
        List<MethodFact> l = new ArrayList<>();
        for (int i = 0; i <= HandlerMatcher.MAX_CANDIDATES; i++) {
            l.add(handler(i + 1, "GET", "/api/v1/r" + i));
        }
        assertThat(new HandlerMatcher(l, null).match("/api/v1{*}", "GET").status()).isEqualTo("UNRESOLVED");
        assertThat(new HandlerMatcher(l.subList(0, HandlerMatcher.MAX_CANDIDATES), null).match("/api/v1{*}", "GET").candidates()).hasSize(HandlerMatcher.MAX_CANDIDATES);
    }
}
