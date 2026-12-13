package com.testmanager.analyzer.common;

import java.util.Map;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

public final class JsonUtil {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private JsonUtil() {
    }

    public static String toJson(Object value) {
        return value == null ? null : MAPPER.writeValueAsString(value);
    }

    public static Map<String, Object> toMap(String json) {
        if (json == null || json.isBlank()) {
            return new java.util.LinkedHashMap<>();
        }
        return MAPPER.readValue(json, new TypeReference<java.util.LinkedHashMap<String, Object>>() {
        });
    }

    public static java.util.List<Object> toList(String json) {
        if (json == null || json.isBlank()) {
            return new java.util.ArrayList<>();
        }
        return MAPPER.readValue(json, new TypeReference<java.util.ArrayList<Object>>() {
        });
    }

    public static <T> T fromJson(String json, Class<T> type) {
        return json == null || json.isBlank() ? null : MAPPER.readValue(json, type);
    }

    /** Any JSON value: Map, List, String, Number, Boolean or null. */
    public static Object parse(String json) {
        return json == null || json.isBlank() ? null : MAPPER.readValue(json, Object.class);
    }
}
