package com.testmanager.analyzer.ai.persist;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.testmanager.analyzer.ai.grounding.AiFacts;
import com.testmanager.analyzer.model.FlowFact;
import com.testmanager.analyzer.model.FlowStep;
import com.testmanager.analyzer.model.MethodFact;
import com.testmanager.analyzer.model.MethodSqlLink;
import com.testmanager.analyzer.model.ParamFact;
import com.testmanager.analyzer.persist.FrontendFactMapper;

/**
 * Loads the grounding facts of a stored RUN (re-annotation, grounding API). Menu and screen facts
 * come from the same RUN (sourceKind FULL) or from the latest completed FRONTEND RUN linked to it.
 */
@Component
public class AiFactLoader {

    private final AiMapper ai;
    private final FrontendFactMapper fe;

    public AiFactLoader(AiMapper ai, FrontendFactMapper fe) {
        this.ai = ai;
        this.fe = fe;
    }

    public AiFacts load(long runId) {
        List<MethodFact> methods = ai.selectMethods(runId);
        Map<Long, MethodFact> byId = new HashMap<>();
        methods.forEach(m -> byId.put(m.getMethodId(), m));
        for (ParamFact p : ai.selectParams(runId)) {
            MethodFact m = byId.get(p.getMethodId());
            if (m != null) {
                m.getParams().add(p);
            }
        }
        List<MethodSqlLink> links = new ArrayList<>();
        for (Map<String, Object> r : ai.selectSqlMaps(runId)) {
            links.add(new MethodSqlLink(((Number) r.get("methodId")).longValue(), ((Number) r.get("sqlStmtId")).longValue(),
                    (String) r.get("mapRule"), (String) r.get("confidence")));
        }
        List<FlowFact> flows = ai.selectFlows(runId);
        Map<Long, FlowFact> flowById = new HashMap<>();
        flows.forEach(f -> flowById.put(f.getFlowId(), f));
        for (FlowStep s : ai.selectSteps(runId)) {
            FlowFact f = flowById.get(s.getFlowId());
            if (f != null) {
                f.getSteps().add(s);
            }
        }
        AiFacts facts = AiFacts.of(runId, methods, ai.selectCalls(runId), ai.selectSqls(runId), links, flows);
        Long feRun = fe.selectMenuPrograms(runId).isEmpty() ? ai.findLinkedFrontendRun(runId) : Long.valueOf(runId);
        if (feRun != null) {
            facts.withFrontend(fe.selectMenus(feRun), fe.selectMenuPrograms(feRun), fe.selectCalls(feRun), fe.selectEvents(feRun));
        }
        for (Map<String, Object> r : ai.selectStoredDesc(runId)) {
            facts.storedDesc.put(r.get("flowId") + ":" + r.get("stepSeq"), (String) r.get("aiDesc"));
        }
        return facts;
    }
}
