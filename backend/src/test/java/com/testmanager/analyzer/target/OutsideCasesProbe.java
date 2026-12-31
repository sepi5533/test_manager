package com.testmanager.analyzer.target;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.testmanager.analyzer.exec.unit.UnitCase;

/** Lets the tests of the runner make the drafts of this package and run them. */
public final class OutsideCasesProbe {

    /** @param ran draft key → its record */
    public record Result(Map<String, Map<String, Object>> ran) {
    }

    private OutsideCasesProbe() {
    }

    public static Result of(String kind, String cls, String method, List<UnitCase.Param> params, String code, Function<List<UnitCase>, Map<String, Map<String, Object>>> run) {
        List<UnitCases.Draft> drafts = OutsideCases.of(kind, cls, method, params, code, null, run::apply);
        List<UnitCase> cases = new ArrayList<>();
        for (int i = 0; i < drafts.size(); i++) {
            cases.add(drafts.get(i).call().as("d" + i, null));
        }
        Map<String, Map<String, Object>> got = run.apply(cases);
        Map<String, Map<String, Object>> out = new LinkedHashMap<>();
        for (int i = 0; i < drafts.size(); i++) {
            if (got.containsKey("d" + i)) {
                out.put(drafts.get(i).key(), got.get("d" + i));
            }
        }
        return new Result(out);
    }
}
