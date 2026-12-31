package com.testmanager.analyzer.target;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.testmanager.analyzer.common.HashUtil;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.exec.engine.BatchRules;
import com.testmanager.analyzer.system.SysValues;
import com.testmanager.analyzer.system.rule.EffectiveSettingsResolver;
import com.testmanager.analyzer.testgen.gen.Spec;
import com.testmanager.analyzer.testgen.gen.SpecValidator;
import com.testmanager.analyzer.testgen.naming.BizCodeResolver;
import com.testmanager.analyzer.testgen.naming.IdAllocator;
import com.testmanager.analyzer.testgen.persist.SpecRepository;
import com.testmanager.analyzer.testgen.persist.TestSpecMapper;

/** Makes the scenario and test cases of a batch target as a DRAFT; cases that exist already are left as they are. */
@Service
public class BatchTestService {

    private final TestTargetService targets;
    private final EffectiveSettingsResolver resolver;
    private final SpecRepository specs;
    private final IdAllocator ids;

    public BatchTestService(TestTargetService targets, EffectiveSettingsResolver resolver, SpecRepository specs, IdAllocator ids) {
        this.targets = targets;
        this.resolver = resolver;
        this.specs = specs;
        this.ids = ids;
    }

    /** body {jobDate?, emptyDate?} (yyyy-MM-dd) → {scenarioId, created, kept}. */
    @Transactional
    public Map<String, Object> create(String code, long targetId, Map<String, Object> body, String user) {
        String u = SysValues.requireUser(user);
        Map<String, Object> t = targets.detail(code, targetId);
        AnalyzerProperties.Target settings = resolver.resolve(code, null, null).settings().getTarget();
        BatchRules rules = BatchRules.of(settings);
        if (!"BATCH".equals(t.get("type"))) {
            throw SysValues.bad("배치 대상만 배치 테스트 케이스를 만들 수 있습니다");
        }
        if (Boolean.TRUE.equals(t.get("excluded"))) {
            throw SysValues.bad("테스트에서 제외한 대상입니다: " + t.get("reason"));
        }
        if (!"MATCHED".equals(t.get("registryState"))) {
            throw SysValues.bad("REGISTRY_ONLY".equals(t.get("registryState")) ? "배치 등록만 있고 소스가 없어 실행할 수 없습니다"
                    : "배치로 등록되지 않아 요청으로 실행할 수 없습니다");
        }
        if (Boolean.FALSE.equals(t.get("runnable"))) {
            throw SysValues.bad("이 테스트 환경에서는 실행 조건이 맞지 않습니다: " + t.get("runCondition"));
        }
        if (!rules.runnable()) {
            throw SysValues.bad("배치 실행 요청 규칙(target.batch-request)을 먼저 정하세요");
        }
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        List<Spec.Case> cases = BatchCases.of(new BatchCases.Input((String) t.get("registryId"),
                t.get("registryName") == null ? (String) t.get("name") : (String) t.get("registryName"), (String) t.get("execName"),
                (String) t.get("registryUseYn"), sendsMail(t), (List<?>) t.get("readTables"),
                (List<?>) t.get("writeTables"), rules.url().contains("{" + BatchCases.DATE + "}"), date(body, "jobDate", "정상 처리 기준일", today),
                date(body, "emptyDate", "대상 없는 기준일", LocalDate.of(1900, 1, 1))));

        String key = (String) t.get("key");
        String hash = HashUtil.sha256Hex(key);
        Spec.Scenario s = specs.loadByFlowKey(code, hash);
        boolean fresh = s == null;
        if (fresh) {
            s = scenario(code, t, key, hash, u);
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
            c.setScenarioId(s.getScenarioId());
            added.add(c);
            s.getCases().add(c);
        }
        TestSpecMapper mapper = specs.mapper();
        if (fresh || !added.isEmpty()) {
            s.setModId(u);
            s.setValidation(SpecValidator.validate(s).toMap());
            if (fresh) {
                mapper.insertScenario(s);
            } else if (mapper.updateScenario(s, s.getLockVersion()) != 1) {
                throw SysValues.bad("시나리오가 그 사이 수정되었습니다. 다시 시도하세요");
            }
            added.forEach(c -> specs.insertCase(c, u));
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("scenarioId", s.getScenarioId());
        out.put("created", added.size());
        out.put("kept", cases.size() - added.size());
        return out;
    }

    private Spec.Scenario scenario(String code, Map<String, Object> t, String key, String hash, String user) {
        List<BizCodeResolver.Rule> rules = specs.bizRules(code);
        BizCodeResolver.Decision biz = BizCodeResolver.resolve(new BizCodeResolver.Target(key, null, (String) t.get("classFqn"), null, null), rules);
        Spec.Scenario s = new Spec.Scenario();
        s.setProjectCode(code);
        s.setBizCode(biz.bizCode());
        s.setScenarioNo(ids.nextScenarioNo(code, biz.bizCode()));
        s.setScenarioId(IdAllocator.scenarioId(biz.bizCode(), s.getScenarioNo()));
        s.setScenarioName("배치 " + (t.get("registryName") == null ? t.get("name") : t.get("registryName")));
        s.setTestKind("BACKEND");
        s.setFlowKey(key);
        s.setFlowKeyHash(hash);
        s.setFlowId(0); // made from the target list, not from a confirmed flow
        s.setFlowVersionNo(0);
        s.setBizDesc(t.get("source") instanceof Map<?, ?> src && src.get("doc") != null ? String.valueOf(src.get("doc")) : null);
        s.setOwnerId(biz.ownerId());
        s.getOrigin().put("bizCodeSource", biz.source());
        s.getHeader().put("testType", "BATCH");
        s.setRegId(user);
        return s;
    }

    /** The batch itself hands a mail to a mail client; a mail deeper in the call tree is not seen here. */
    private static boolean sendsMail(Map<String, Object> t) {
        return t.get("externalCalls") instanceof List<?> l && l.stream().anyMatch(c -> c instanceof Map<?, ?> m && "MAIL".equals(m.get("kind")));
    }

    private static LocalDate date(Map<String, Object> body, String key, String label, LocalDate def) {
        String v = SysValues.text(body == null ? Map.of() : body, key, 10, label);
        try {
            return v == null ? def : LocalDate.parse(v);
        } catch (DateTimeParseException e) {
            throw SysValues.bad(label + "은 yyyy-MM-dd 형식이어야 합니다: " + v);
        }
    }
}
