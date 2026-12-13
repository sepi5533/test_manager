package com.testmanager.analyzer.ai.cache;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** Cache without a database (tests, in-memory analysis). */
public class InMemoryAnnotationCache implements AnnotationCache {

    private final Map<String, Entry> entries = new ConcurrentHashMap<>();
    private final AtomicInteger hits = new AtomicInteger();

    @Override
    public String get(String cacheKey) {
        Entry e = entries.get(cacheKey);
        if (e == null) {
            return null;
        }
        hits.incrementAndGet();
        return e.resultJson();
    }

    @Override
    public void put(Entry entry) {
        entries.put(entry.cacheKey(), entry);
    }

    public int size() {
        return entries.size();
    }

    public int hits() {
        return hits.get();
    }
}
