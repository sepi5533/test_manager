package com.testmanager.analyzer.ai;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/** Live counters of one AI job, read by GET /runs/{runId}/ai/status (design 14장). */
public class AiProgress {

    public volatile String state = "QUEUED";   // QUEUED / PASS1 / PASS2 / DONE / FAILED
    public volatile String message;
    public final long createdAt = System.currentTimeMillis();
    public volatile long startedAt;
    public volatile long finishedAt;
    public final AtomicInteger totalMethods = new AtomicInteger();
    public final AtomicInteger doneMethods = new AtomicInteger();
    public final AtomicInteger cacheHits = new AtomicInteger();
    public final AtomicInteger failedMethods = new AtomicInteger();
    public final AtomicInteger totalFlows = new AtomicInteger();
    public final AtomicInteger doneFlows = new AtomicInteger();
    public final AtomicInteger failedFlows = new AtomicInteger();
    public final AtomicInteger calls = new AtomicInteger();
    public final AtomicInteger retries = new AtomicInteger();
    public final AtomicLong promptTokens = new AtomicLong();
    public final AtomicLong completionTokens = new AtomicLong();

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("state", state);
        m.put("message", message);
        m.put("methods", Map.of("total", totalMethods.get(), "done", doneMethods.get(), "cacheHits", cacheHits.get(),
                "failed", failedMethods.get()));
        m.put("flows", Map.of("total", totalFlows.get(), "done", doneFlows.get(), "failed", failedFlows.get()));
        m.put("calls", calls.get());
        m.put("retries", retries.get());
        m.put("promptTokens", promptTokens.get());
        m.put("completionTokens", completionTokens.get());
        long end = finishedAt > 0 ? finishedAt : System.currentTimeMillis();
        m.put("elapsedMs", startedAt == 0 ? 0 : end - startedAt);
        return m;
    }
}
