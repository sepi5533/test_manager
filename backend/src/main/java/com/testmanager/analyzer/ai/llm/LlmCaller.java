package com.testmanager.analyzer.ai.llm;

import java.util.concurrent.atomic.AtomicInteger;

import com.testmanager.analyzer.common.ErrorCode;

/**
 * Transport resilience for one AI run (design 11.3): exponential backoff on AI-001
 * (initial, ×2, ×4 …, {@code maxAttempts} in total), no retry on AI-006, and a circuit breaker that
 * refuses every further call after {@code circuitOpenAfter} consecutive failed requests, so a dead
 * engine does not hold the RUN. Each attempt is reported to the listener (TB_AI_CALL_LOG rows).
 */
public class LlmCaller {

    public interface AttemptListener {
        void onAttempt(int attempt, LlmResponse response, LlmException error, long latencyMs);
    }

    private final LlmClient client;
    private final int maxAttempts;
    private final long initialBackoffMillis;
    private final int circuitOpenAfter;
    private final GpuLease lease;
    private final AtomicInteger consecutiveFailures = new AtomicInteger();
    private volatile boolean open;

    public LlmCaller(LlmClient client, int maxAttempts, long initialBackoffMillis, int circuitOpenAfter, GpuLease lease) {
        this.client = client;
        this.maxAttempts = Math.max(1, maxAttempts);
        this.initialBackoffMillis = Math.max(0, initialBackoffMillis);
        this.circuitOpenAfter = Math.max(1, circuitOpenAfter);
        this.lease = lease;
    }

    public String engine() {
        return client.engine();
    }

    public boolean isOpen() {
        return open;
    }

    public LlmResponse call(LlmRequest request, AttemptListener listener) {
        LlmException last = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            if (open) {
                throw LlmException.circuit("연속 실패 " + circuitOpenAfter + "회로 회로 차단됨");
            }
            long t0 = System.currentTimeMillis();
            try {
                LlmResponse res = invoke(request);
                consecutiveFailures.set(0);
                listener.onAttempt(attempt, res, null, res.latencyMs());
                return res;
            } catch (LlmException e) {
                last = e;
                listener.onAttempt(attempt, null, e, System.currentTimeMillis() - t0);
                if (!e.retryable() || attempt == maxAttempts) {
                    break;
                }
                sleep(initialBackoffMillis << (attempt - 1));
            }
        }
        if (last.code() == ErrorCode.AI_001 && consecutiveFailures.incrementAndGet() >= circuitOpenAfter) {
            open = true;
        }
        throw last;
    }

    private LlmResponse invoke(LlmRequest request) {
        if (lease == null) {
            return client.chat(request);
        }
        try {
            lease.acquire();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw LlmException.transport("GPU 대기 중단", e);
        }
        try {
            return client.chat(request);
        } finally {
            lease.release();
        }
    }

    private static void sleep(long millis) {
        if (millis <= 0) {
            return;
        }
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw LlmException.transport("재시도 대기 중단", e);
        }
    }
}
