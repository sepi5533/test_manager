package com.testmanager.analyzer.ai.grounding;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Short evidence ids valid inside one grounding (design 6.1): M method, P parameter, C call,
 * S SQL, T table, R rule verdict, U menu/screen. The server keeps the id → real key table and turns
 * the ids of an answer back into keys (AI_EVIDENCE_JSON).
 */
public final class EvidenceIds {

    public record Evidence(String type, Object key) {
    }

    private final Map<Character, Integer> counters = new HashMap<>();
    private final Map<String, Evidence> byId = new LinkedHashMap<>();
    private final Map<String, String> idByKey = new HashMap<>();

    /** Same (prefix, key) gives the same id. */
    public String add(char prefix, String type, Object key) {
        String k = prefix + "|" + key;
        String existing = idByKey.get(k);
        if (existing != null) {
            return existing;
        }
        int n = counters.merge(prefix, 1, Integer::sum);
        String id = String.valueOf(prefix) + n;
        byId.put(id, new Evidence(type, key));
        idByKey.put(k, id);
        return id;
    }

    public boolean contains(String id) {
        return byId.containsKey(id);
    }

    public Evidence get(String id) {
        return byId.get(id);
    }

    public Map<String, Evidence> all() {
        return byId;
    }
}
