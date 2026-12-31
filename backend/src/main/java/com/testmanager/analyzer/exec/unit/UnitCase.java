package com.testmanager.analyzer.exec.unit;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One call of a method as a JUnit test: what the UNIT_CALL step stores.
 *
 * @param args   parameter name → plain value (markers: see resources/unit/Unit.java)
 * @param outside the server on the other side of an interface (see resources/unit/Outside.java); empty: none
 * @param expect  {"return": ..} or {"throws": {..}}, "calls" and "sent"; null: only record what happens
 */
public record UnitCase(String id, String name, String classFqn, String method, List<Param> params, Map<String, Object> args, boolean emptyMocks,
                       Map<String, Object> stubs, Map<String, Object> self, List<String> sampleKeys, List<String> ignore, Map<String, Object> outside, Map<String, Object> expect) {

    public record Param(String type, String name) {
    }

    public UnitCase as(String newId, Map<String, Object> newExpect) {
        return new UnitCase(newId, name, classFqn, method, params, args, emptyMocks, stubs, self, sampleKeys, ignore, outside, newExpect);
    }

    public UnitCase ignoring(List<String> paths) {
        return new UnitCase(id, name, classFqn, method, params, args, emptyMocks, stubs, self, sampleKeys, paths, outside, expect);
    }

    /** Target of the step; the arguments are the step's input. */
    public Map<String, Object> target() {
        Map<String, Object> t = new LinkedHashMap<>();
        t.put("classFqn", classFqn);
        t.put("method", method);
        t.put("params", params.stream().map(p -> Map.of("type", p.type(), "name", p.name())).toList());
        t.put("emptyMocks", emptyMocks);
        t.put("stubs", stubs);
        t.put("self", self);
        t.put("sampleKeys", sampleKeys);
        t.put("ignore", ignore);
        if (!outside.isEmpty()) {
            t.put("outside", outside);
        }
        t.put("expect", expect);
        return t;
    }

    public static UnitCase of(String id, String name, Map<String, Object> target, Map<String, Object> input) {
        List<Param> ps = list(target.get("params")).stream().map(o -> (Map<?, ?>) o)
                .map(m -> new Param(String.valueOf(m.get("type")), String.valueOf(m.get("name")))).toList();
        return new UnitCase(id, name, (String) target.get("classFqn"), (String) target.get("method"), ps, input == null ? Map.of() : input,
                Boolean.TRUE.equals(target.get("emptyMocks")), map(target.get("stubs")), map(target.get("self")), strings(target.get("sampleKeys")),
                strings(target.get("ignore")), map(target.get("outside")), target.get("expect") == null ? null : map(target.get("expect")));
    }

    private static List<String> strings(Object o) {
        return list(o).stream().map(String::valueOf).toList();
    }

    private static List<?> list(Object o) {
        return o instanceof List<?> l ? l : List.of();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object o) {
        return o instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }
}
