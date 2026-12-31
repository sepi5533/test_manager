package com.testmanager.analyzer.target;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.testgen.gen.Spec;

/**
 * Test cases of a batch by viewpoint (테스트기능고도화설계서 7장): normal, nothing to do, run twice, date edges, wrong date, unknown
 * batch, two requests at once. Rules only; what cannot be known from the source (is a duplicate allowed?) is left to a person.
 */
final class BatchCases {

    static final String DATE = "jobDate";

    /** @param emptyDate a date the batch has nothing to do for */
    record Input(String registryId, String name, String execName, String useYn, boolean sendsMail, List<?> readTables, List<?> writeTables,
                 boolean dated, LocalDate normalDate, LocalDate emptyDate) {
    }

    private record Expect(String outcome, String change, String text) {
    }

    private BatchCases() {
    }

    static List<Spec.Case> of(Input in) {
        List<Spec.Case> out = new ArrayList<>();
        boolean writes = !in.writeTables().isEmpty();
        String any = writes ? "ANY" : "NONE"; // ANY with nothing changed is judged by a person
        String day = in.normalDate().toString();
        out.add(make(in, "NORMAL", "NORMAL", "H", "정상 처리", "처리할 대상이 있는 기준일로 실행해 결과가 저장되는지 확인", "ONCE", day, in.registryId(),
                writes ? new Expect("SUCCESS", "SOME", "배치가 성공하고 처리 대상 테이블에 결과가 저장된다. 읽기만 하는 테이블은 바뀌지 않는다")
                        : new Expect("SUCCESS", "NONE", "배치가 성공하고 데이터는 바뀌지 않는다")));
        if (in.dated()) {
            out.add(make(in, "NO_DATA", "ALTERNATE", "M", "처리 대상 없음", "처리할 대상이 없는 기준일로 실행해도 오류 없이 끝나는지 확인", "ONCE",
                    in.emptyDate().toString(), in.registryId(), new Expect("SUCCESS", "NONE", "배치가 성공하고 데이터는 바뀌지 않는다")));
        }
        if (writes) {
            out.add(make(in, "RERUN", "ALTERNATE", "H", "같은 조건으로 재실행", "같은 기준일로 두 번 실행했을 때 중복 저장 여부 확인", "TWICE", day, in.registryId(),
                    new Expect("SUCCESS", "REVIEW", "두 번 모두 성공한다. 두 번째 실행에서 중복 저장이 허용되는지는 담당자가 판정한다")));
        }
        if (in.dated()) {
            LocalDate last = in.normalDate().withDayOfMonth(in.normalDate().lengthOfMonth());
            out.add(make(in, "MONTH_END", "BOUNDARY", "M", "월말 기준일", "월의 마지막 날을 기준일로 실행", "ONCE", last.toString(), in.registryId(),
                    new Expect("SUCCESS", any, "배치가 성공하고 처리 대상 테이블 외에는 바뀌지 않는다. 아무것도 바뀌지 않으면 담당자가 판정한다")));
            out.add(make(in, "LEAP_DAY", "BOUNDARY", "M", "윤일 기준일", "2월 29일을 기준일로 실행", "ONCE", "2024-02-29", in.registryId(),
                    new Expect("SUCCESS", any, "배치가 성공하고 처리 대상 테이블 외에는 바뀌지 않는다. 아무것도 바뀌지 않으면 담당자가 판정한다")));
            out.add(make(in, "BAD_DATE", "EXCEPTION", "H", "기준일 형식 오류", "없는 날짜를 기준일로 요청", "ONCE", "2026-13-45", in.registryId(),
                    new Expect("REJECT", "NONE", "요청이 거부되고 데이터는 바뀌지 않는다")));
        }
        out.add(make(in, "UNKNOWN_ID", "EXCEPTION", "M", "등록되지 않은 배치", "없는 배치 ID로 요청", "ONCE", day, "TM_NOT_EXIST",
                new Expect("REJECT", "NONE", "요청이 거부되고 데이터는 바뀌지 않는다")));
        out.add(make(in, "PARALLEL", "ALTERNATE", "M", "동시 실행", "같은 배치를 동시에 두 번 요청", "PARALLEL", day, in.registryId(),
                new Expect("SUCCESS", any, "한 건만 처리되고 나머지는 거부된다. 둘 다 처리되면 담당자가 판정한다")));
        return out;
    }

    private static Spec.Case make(Input in, String key, String type, String priority, String name, String purpose, String mode, String date,
                                  String registryId, Expect e) {
        boolean reject = "REJECT".equals(e.outcome());
        Spec.Case c = new Spec.Case();
        c.setTcKey("U:BATCH:" + key); // U: is kept when the scenario is generated again from a flow
        c.setTcType(type);
        c.setPriority(priority);
        c.setTcName(in.name() + " - " + name);
        c.setPurpose(purpose);
        c.setPrecondition("테스트 DB에서만 실행한다. 실행하면 데이터가 실제로 바뀌며 자동으로 되돌리지 않는다."
                + ("NORMAL".equals(key) && in.dated() ? " 기준일에 처리할 대상이 있어야 한다." : ""));
        c.setExpectedKind(reject || "NONE".equals(e.change()) ? "NOT_REFLECTED" : "REFLECTED");
        c.setVerifyMethod("실행 전후 데이터 비교");
        c.setExecChannel("BATCH");

        Map<String, Object> expect = new LinkedHashMap<>();
        expect.put("outcome", e.outcome());
        expect.put("change", e.change());
        Map<String, Object> target = new LinkedHashMap<>();
        target.put("job", in.name());
        target.put("registryId", registryId);
        target.put("execName", in.execName());
        target.put("registryUseYn", in.useYn());
        target.put("sendsMail", in.sendsMail());
        target.put("mode", mode);
        target.put("writeTables", in.writeTables());
        target.put("readTables", in.readTables());
        target.put("expect", expect);
        Spec.Step run = new Spec.Step();
        run.setActionKind("BATCH_RUN");
        run.setActionDesc("배치 실행: " + in.name() + " (" + registryId + ")");
        run.setTarget(target);
        if (in.dated()) {
            run.setInput(new LinkedHashMap<>(Map.of(DATE, date)));
        }
        run.setExpectedDesc(reject ? "요청이 거부된다" : "PARALLEL".equals(mode) ? "한 건 이상 처리되고 서버 오류가 없다" : "배치가 성공으로 끝난다");
        Spec.Step diff = new Spec.Step();
        diff.setActionKind("VERIFY_DIFF");
        diff.setActionDesc("실행 전후 데이터 비교");
        diff.setTarget(new LinkedHashMap<>(Map.of("expect", expect)));
        diff.setExpectedDesc(e.text());
        c.getSteps().add(run);
        c.getSteps().add(diff);
        return c;
    }
}
