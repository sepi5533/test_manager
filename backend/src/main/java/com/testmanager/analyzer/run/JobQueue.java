package com.testmanager.analyzer.run;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Component;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.config.AnalyzerProperties;

import jakarta.annotation.PreDestroy;

/** Single worker (design 6.2): bounds DB load and SymbolSolver memory. */
@Component
public class JobQueue {

    private final ThreadPoolExecutor executor;

    public JobQueue(AnalyzerProperties props) {
        this.executor = new ThreadPoolExecutor(1, 1, 0, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(props.getQueue().getCapacity()), r -> {
                    Thread t = new Thread(r, "analyzer-worker");
                    t.setDaemon(true);
                    return t;
                });
    }

    public void submit(Runnable job) {
        try {
            executor.execute(job);
        } catch (RejectedExecutionException e) {
            throw new AnalyzerException(ErrorCode.API_003, "analysis queue is full");
        }
    }

    public int queued() {
        return executor.getQueue().size();
    }

    @PreDestroy
    void shutdown() {
        executor.shutdownNow();
    }
}
