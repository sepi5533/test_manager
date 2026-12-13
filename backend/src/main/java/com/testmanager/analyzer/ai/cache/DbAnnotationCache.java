package com.testmanager.analyzer.ai.cache;

import org.springframework.stereotype.Component;

import com.testmanager.analyzer.ai.persist.AiMapper;

/** TB_AI_ANNOT_CACHE (design 13.3). Each call commits on its own, so a cached answer survives a stop. */
@Component
public class DbAnnotationCache implements AnnotationCache {

    private final AiMapper mapper;

    public DbAnnotationCache(AiMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public String get(String cacheKey) {
        String json = mapper.findCache(cacheKey);
        if (json != null) {
            mapper.touchCache(cacheKey);
        }
        return json;
    }

    @Override
    public void put(Entry entry) {
        mapper.mergeCache(entry);
    }

    public int purge(int ttlDays) {
        return mapper.purgeCache(ttlDays);
    }
}
