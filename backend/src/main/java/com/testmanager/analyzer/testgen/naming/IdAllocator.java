package com.testmanager.analyzer.testgen.naming;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.testmanager.analyzer.testgen.persist.TestSpecMapper;

/**
 * Serial numbers of scenario / TC IDs (step4 6.2, 6.3): TB_TEST_ID_SEQ row locked with
 * SELECT … FOR UPDATE. A number once issued is never reused, also when the caller's transaction
 * later fails (each allocation commits on its own).
 */
@Component
public class IdAllocator {

    private final TestSpecMapper mapper;

    public IdAllocator(TestSpecMapper mapper) {
        this.mapper = mapper;
    }

    public static String scenarioId(String bizCode, int no) {
        return bizCode + "_" + String.format(no > 999 ? "%04d" : "%03d", no);
    }

    public static String tcId(String bizCode, String scenarioId, int no) {
        return bizCode + "_" + scenarioId + "_CASE_" + String.format(no > 99 ? "%03d" : "%02d", no);
    }

    /** Next scenario number of a business code (scope 'S:{BIZ}'). */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int nextScenarioNo(String projectCode, String bizCode) {
        Integer floor = mapper.maxScenarioNo(projectCode, bizCode);
        return next(projectCode, "S:" + bizCode, floor == null ? 0 : floor);
    }

    /** Next TC number of a scenario (scope 'C:{SCENARIO_ID}'). */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int nextCaseNo(String projectCode, String scenarioId, int floor) {
        return next(projectCode, "C:" + scenarioId, floor);
    }

    private int next(String projectCode, String scope, int floor) {
        for (int attempt = 0; attempt < 3; attempt++) {
            Integer cur = mapper.lockSeq(projectCode, scope);
            if (cur == null) {
                try {
                    int no = floor + 1;
                    mapper.insertSeq(projectCode, scope, no + 1);
                    return no;
                } catch (DuplicateKeyException e) {
                    continue; // another thread created the row: lock it on the next attempt
                }
            }
            int no = Math.max(cur, floor + 1);
            mapper.updateSeq(projectCode, scope, no + 1);
            return no;
        }
        throw new IllegalStateException("ID 채번 실패: " + scope);
    }
}
