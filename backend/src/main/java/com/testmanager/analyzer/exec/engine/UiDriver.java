package com.testmanager.analyzer.exec.engine;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * A browser that runs the UI steps of one TC (step5 12, Phase 4). {@link PlaywrightBridge} drives runner/tm-runner.js;
 * tests use a fake. Every call answers with what was observed (URL, HTTP status, dialogs, visible messages, screenshot);
 * the verdict is made by {@link TcRunner} with {@link UiJudge}.
 */
public interface UiDriver extends AutoCloseable {

    /** Opens a browser session with the application's login cookies; screenshots go to {@code evidenceDir}. */
    interface Factory {
        UiDriver open(String baseUrl, Map<String, String> cookies, List<String> allowedHosts, Path evidenceDir) throws UiFailure;
    }

    /** The browser could not be started or stopped answering. */
    class UiFailure extends Exception {
        public UiFailure(String message) {
            super(message);
        }
    }

    Map<String, Object> gotoUrl(int seq, String url) throws UiFailure;

    /** Opens an address and waits for the request {@code waitMethod waitUrl} the screen sends by itself (response as in click). */
    Map<String, Object> openAndWait(int seq, String url, String waitMethod, String waitUrl) throws UiFailure;

    /**
     * Opens {@code url} the way a legacy screen does: a form POST from the current page with {@code form} as hidden fields,
     * so the address keeps no query string (URL-pattern security such as eGov's regex resource rules rejects one).
     */
    Map<String, Object> postForm(int seq, String url, Map<String, String> form) throws UiFailure;

    /** fields: {key, value, locators[], label, inputType}. */
    Map<String, Object> fill(int seq, List<Map<String, Object>> fields) throws UiFailure;

    /** Clicks the first visible match of {@code locators} / {@code text}, waiting for {@code waitMethod waitUrl} when given. */
    Map<String, Object> click(int seq, String text, List<String> locators, String waitMethod, String waitUrl) throws UiFailure;

    /** Current URL, title, dialogs since the last call, visible message texts, screenshot. */
    Map<String, Object> observe(int seq) throws UiFailure;

    /**
     * Sets search conditions on the current page (filters: {names[], value}), clicks its search button and captures the
     * result; {@code found}: which of {@code find} the page shows. Evidence only.
     */
    default Map<String, Object> research(int seq, List<Map<String, Object>> filters, List<String> find) throws UiFailure {
        return Map.of("ok", true, "applied", List.of(), "searched", false);
    }

    @Override
    void close();
}
