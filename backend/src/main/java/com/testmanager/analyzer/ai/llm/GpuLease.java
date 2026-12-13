package com.testmanager.analyzer.ai.llm;

import java.util.concurrent.Semaphore;

import org.springframework.stereotype.Component;

import com.testmanager.analyzer.config.AnalyzerProperties;

/**
 * GPU work serialization (design 12.4). Every sLLM call holds one permit. A browser runner
 * (Playwright, Phase 4) calls {@link #acquireExclusive()} when {@code analyzer.gpu.exclusive=true},
 * so inference and browser execution never overlap on a single node.
 */
@Component
public class GpuLease {

    private final int permits;
    private final Semaphore semaphore;
    private final boolean exclusive;

    public GpuLease(AnalyzerProperties props) {
        this.permits = Math.max(1, props.getAi().getProfiles().values().stream()
                .mapToInt(AnalyzerProperties.Profile::getConcurrency).max().orElse(1));
        this.semaphore = new Semaphore(permits, true);
        this.exclusive = props.getGpu().isExclusive();
    }

    public void acquire() throws InterruptedException {
        semaphore.acquire();
    }

    public void release() {
        semaphore.release();
    }

    /** All permits (no inference running) when exclusive mode is on; a no-op otherwise. */
    public Runnable acquireExclusive() throws InterruptedException {
        if (!exclusive) {
            return () -> {
            };
        }
        semaphore.acquire(permits);
        return () -> semaphore.release(permits);
    }

    public int permits() {
        return permits;
    }

    public int available() {
        return semaphore.availablePermits();
    }
}
