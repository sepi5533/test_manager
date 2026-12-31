package com.testmanager.analyzer.target;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.testmanager.analyzer.common.HashUtil;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.system.SysValues;
import com.testmanager.analyzer.testgen.gen.Spec;
import com.testmanager.analyzer.testgen.gen.SpecValidator;
import com.testmanager.analyzer.testgen.naming.BizCodeResolver;
import com.testmanager.analyzer.testgen.naming.IdAllocator;
import com.testmanager.analyzer.testgen.persist.SpecRepository;
import com.testmanager.analyzer.testgen.persist.TestSpecMapper;

/** Stores the test cases made from a target as a DRAFT scenario of its flow key; cases that exist already are left as they are. */
@Component
class TargetScenarios {

    private final SpecRepository specs;
    private final IdAllocator ids;

    TargetScenarios(SpecRepository specs, IdAllocator ids) {
        this.specs = specs;
        this.ids = ids;
    }

    /** Inside the caller's transaction. → {scenarioId, created, kept} */
    Map<String, Object> save(String code, Map<String, Object> target, String name, String testType, List<Spec.Case> cases, String user) {
        String key = (String) target.get("key");
        String hash = HashUtil.sha256Hex(key);
        Spec.Scenario s = specs.loadByFlowKey(code, hash);
        boolean fresh = s == null;
        if (fresh) {
            s = scenario(code, target, name, testType, key, hash, user);
        } else {
            s = specs.loadLocked(s.getScenarioId());
            if (!"DRAFT".equals(s.getStatus())) {
                throw SysValues.bad("시나리오 " + s.getScenarioId() + "이(가) 확정 또는 폐기 상태입니다. 수정을 시작한 뒤 다시 만드세요");
            }
        }
        Set<String> have = s.getCases().stream().map(Spec.Case::getTcKey).collect(Collectors.toSet());
        int floor = s.getCases().stream().mapToInt(Spec.Case::getTcNo).max().orElse(0);
        List<Spec.Case> added = new ArrayList<>();
        for (Spec.Case c : cases) {
            if (have.contains(c.getTcKey())) {
                continue;
            }
            floor = ids.nextCaseNo(code, s.getScenarioId(), floor);
            c.setTcNo(floor);
            c.setTcId(IdAllocator.tcId(s.getBizCode(), s.getScenarioId(), floor));
            c.setTcName(Texts.cut(c.getTcName(), 255));
            c.setScenarioId(s.getScenarioId());
            added.add(c);
            s.getCases().add(c);
        }
        TestSpecMapper mapper = specs.mapper();
        if (fresh || !added.isEmpty()) {
            s.setModId(user);
            s.setValidation(SpecValidator.validate(s).toMap());
            if (fresh) {
                mapper.insertScenario(s);
            } else if (mapper.updateScenario(s, s.getLockVersion()) != 1) {
                throw SysValues.bad("시나리오가 그 사이 수정되었습니다. 다시 시도하세요");
            }
            added.forEach(c -> specs.insertCase(c, user));
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("scenarioId", s.getScenarioId());
        out.put("created", added.size());
        out.put("kept", cases.size() - added.size());
        return out;
    }

    private Spec.Scenario scenario(String code, Map<String, Object> t, String name, String testType, String key, String hash, String user) {
        List<BizCodeResolver.Rule> rules = specs.bizRules(code);
        BizCodeResolver.Decision biz = BizCodeResolver.resolve(new BizCodeResolver.Target(key, null, (String) t.get("classFqn"), null, null), rules);
        Spec.Scenario s = new Spec.Scenario();
        s.setProjectCode(code);
        s.setBizCode(biz.bizCode());
        s.setScenarioNo(ids.nextScenarioNo(code, biz.bizCode()));
        s.setScenarioId(IdAllocator.scenarioId(biz.bizCode(), s.getScenarioNo()));
        s.setScenarioName(Texts.cut(name, 200));
        s.setTestKind("BACKEND");
        s.setFlowKey(key);
        s.setFlowKeyHash(hash);
        s.setFlowId(0); // made from the target list, not from a confirmed flow
        s.setFlowVersionNo(0);
        s.setBizDesc(t.get("source") instanceof Map<?, ?> src && src.get("doc") != null ? String.valueOf(src.get("doc")) : null);
        s.setOwnerId(biz.ownerId());
        s.getOrigin().put("bizCodeSource", biz.source());
        s.getHeader().put("testType", testType);
        s.setRegId(user);
        return s;
    }
}
