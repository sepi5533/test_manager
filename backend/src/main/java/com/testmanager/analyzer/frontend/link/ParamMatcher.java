package com.testmanager.analyzer.frontend.link;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.frontend.model.ApiCallFact;
import com.testmanager.analyzer.frontend.model.ParamBindingFact;

/**
 * Screen parameters ↔ backend parameters of the matched handler (design 5.6): MATCHED, FE_ONLY
 * (sent but not accepted) and BE_ONLY (required @RequestParam never sent).
 */
public final class ParamMatcher {

    private ParamMatcher() {
    }

    public static void match(ApiCallFact call, BackendModel be) {
        if (!"MATCHED".equals(call.getMatchStatus()) || call.getTargetMethodId() == null) {
            return;
        }
        long methodId = call.getTargetMethodId();
        Map<String, String> paths = be.paramPaths(methodId);
        Set<String> sent = new HashSet<>();
        for (ParamBindingFact p : call.getParams()) {
            p.setBackendMethodId(methodId);
            String name = p.getParamName();
            String path = paths.get(name);
            if (path == null && name.contains(".")) {
                path = paths.get(name.substring(name.lastIndexOf('.') + 1));
            }
            if (path != null) {
                p.setBackendParamPath(Texts.cut(path, 500));
                p.setMatchStatus("MATCHED");
            } else {
                p.setMatchStatus("FE_ONLY");
            }
            sent.add(name);
        }
        for (String required : be.requiredQueryParams(methodId)) {
            if (!sent.contains(required)) {
                ParamBindingFact p = new ParamBindingFact();
                p.setCallId(call.getCallId());
                p.setParamSeq(call.getParams().size() + 1);
                p.setParamName(Texts.cut(required, 200));
                p.setValueSource("UNKNOWN");
                p.setBackendMethodId(methodId);
                p.setBackendParamPath(Texts.cut(paths.getOrDefault(required, "@RequestParam " + required), 500));
                p.setMatchStatus("BE_ONLY");
                call.getParams().add(p);
            }
        }
    }
}
