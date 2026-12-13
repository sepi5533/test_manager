package com.testmanager.analyzer.ai.cache;

/**
 * Pass 1 result cache across RUNs (design 13.3). The stored answer keeps the short evidence ids;
 * they are mapped back with the current grounding, whose content hash is part of the key.
 */
public interface AnnotationCache {

    record Entry(String cacheKey, String methodKeyHash, String bodyHash, String groundingHash, String model,
                 String promptVersion, String resultJson) {
    }

    /** The answer JSON or null; a hit is counted. */
    String get(String cacheKey);

    void put(Entry entry);

    AnnotationCache NONE = new AnnotationCache() {
        @Override
        public String get(String cacheKey) {
            return null;
        }

        @Override
        public void put(Entry entry) {
        }
    };
}
