package com.testmanager.analyzer.target;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.exec.engine.BatchRules;
import com.testmanager.analyzer.system.SysValues;
import com.testmanager.analyzer.system.rule.EffectiveSettingsResolver;
import com.testmanager.analyzer.testgen.gen.Spec;

/** Makes the scenario and test cases of a batch target as a DRAFT; cases that exist already are left as they are. */
@Service
public class BatchTestService {

    private final TestTargetService targets;
    private final EffectiveSettingsResolver resolver;
    private final TargetScenarios scenarios;

    public BatchTestService(TestTargetService targets, EffectiveSettingsResolver resolver, TargetScenarios scenarios) {
        this.targets = targets;
        this.resolver = resolver;
        this.scenarios = scenarios;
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

        return scenarios.save(code, t, "배치 " + (t.get("registryName") == null ? t.get("name") : t.get("registryName")), "BATCH", cases, u);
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
