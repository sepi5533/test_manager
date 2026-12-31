package com.testmanager.analyzer.target;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import com.testmanager.analyzer.exec.engine.ApiExpect;
import com.testmanager.analyzer.testgen.gen.Spec;

/**
 * Test cases of a reading API no screen calls (테스트기능고도화설계서 5.2): normal answer, no login, no permission, a key that does
 * not exist, wrong input. Rules only. APIs that change data go through the confirmed flow, which also checks the tables.
 */
final class ApiCases {

    private static final Pattern CHOICES = Pattern.compile("[\\w.-]+(\\|[\\w.-]+)*");
    private static final String NO_SUCH = "TM_NOT_EXIST";
    private static final int LONG = 2000;

    /** @param required the request fails without it (a path variable always is) */
    record Param(String name, String in, String type, boolean required) {

        boolean number() {
            return type != null && type.replaceAll("^.*\\.", "").matches("(?i)int|integer|long|short|bigdecimal|biginteger|double|float");
        }

        boolean text() {
            return type != null && type.replaceAll("^.*\\.", "").equals("String");
        }
    }

    /** @param pick data preparation that reads real key values, null when the source does not tell the column */
    record Input(String name, String method, String urls, List<Param> params, Map<String, Object> pick, String pickText) {
    }

    private ApiCases() {
    }

    static List<Spec.Case> of(Input in) {
        String url = ApiExpect.firstUrl(in.urls());
        Map<String, String> vars = ApiExpect.variables(url);
        Map<String, Object> fixed = new LinkedHashMap<>(); // {scope:a|b}: one of the values the mapping allows
        vars.forEach((k, p) -> {
            if (p != null && CHOICES.matcher(p).matches()) {
                fixed.put(k, p.split("\\|")[0]);
            }
        });
        List<Param> keys = new ArrayList<>(); // values a person or the DB has to give
        for (Param p : in.params()) {
            boolean path = "PATH".equals(p.in());
            if (path ? vars.containsKey(p.name()) && !fixed.containsKey(p.name()) : "QUERY".equals(p.in()) && p.required()) {
                keys.add(p);
            }
        }
        vars.keySet().stream().filter(v -> !fixed.containsKey(v) && keys.stream().noneMatch(k -> k.name().equals(v)))
                .forEach(v -> keys.add(new Param(v, "PATH", "String", true)));
        List<String> names = keys.stream().map(Param::name).toList();
        Map<String, Object> none = new LinkedHashMap<>(fixed);
        keys.forEach(k -> none.put(k.name(), k.number() ? (Object) 987654321 : NO_SUCH));

        List<Spec.Case> out = new ArrayList<>();
        Map<String, Object> real = new LinkedHashMap<>(fixed);
        names.forEach(n -> real.put(n, null));
        Spec.Case normal = make(in, url, "NORMAL", "NORMAL", "H", "정상 조회", "있는 자료를 조회하면 정상 응답과 내용을 받는지 확인", real, names, ApiExpect.OK,
                "정상 응답(HTTP 2xx)이고 조회 결과가 있다. 0건이면 담당자가 판정한다", false);
        if (!names.isEmpty()) {
            normal.setPrecondition(in.pick() == null ? "입력값(" + String.join(", ", names) + ")에 있는 자료의 값을 넣어야 한다. 넣지 않으면 실행하지 않는다."
                    : "입력값은 실행할 때 DB에서 고른다: " + in.pickText());
            if (in.pick() != null) {
                normal.setDataPrep(new LinkedHashMap<>(in.pick()));
            }
        }
        out.add(normal);
        out.add(make(in, url, "NO_LOGIN", "EXCEPTION", "H", "로그인하지 않은 요청", "로그인하지 않으면 차단되는지 확인", none, List.of(), ApiExpect.NO_LOGIN,
                "로그인을 요구하며 거부한다 (HTTP 401·403 또는 로그인 화면)", true));
        Spec.Case auth = make(in, url, "AUTH", "EXCEPTION", "M", "권한 없는 사용자", "이 기능의 권한이 없는 계정이면 차단되는지 확인", none, List.of(), ApiExpect.REFUSED,
                "권한이 없다는 응답(HTTP 403)을 받는다. 권한 없는 계정이 필요해 담당자가 수행한다", false);
        auth.getHeader().put("testCategory", "AUTH");
        out.add(auth);
        if (!keys.isEmpty()) {
            out.add(make(in, url, "NOT_FOUND", "EXCEPTION", "M", "없는 자료", "없는 값으로 조회해도 서버 오류 없이 처리하는지 확인", none, List.of(), ApiExpect.NOT_FOUND,
                    "없다는 응답 또는 0건이다. 서버 오류(HTTP 5xx)가 아니다", false));
        }
        Param gone = keys.stream().filter(k -> "QUERY".equals(k.in())).findFirst().orElse(null);
        if (gone != null) {
            Map<String, Object> v = new LinkedHashMap<>(none);
            v.remove(gone.name());
            out.add(make(in, url, "MISSING:" + gone.name(), "EXCEPTION", "M", "필수값 " + gone.name() + " 누락", "필수값이 없으면 거부하는지 확인", v, List.of(),
                    ApiExpect.REFUSED, "입력 오류로 거부한다 (HTTP 4xx). 서버 오류(HTTP 5xx)가 아니다", false));
        }
        in.params().stream().filter(p -> p.number() && ("QUERY".equals(p.in()) || names.contains(p.name()))).findFirst().ifPresent(p -> {
            Map<String, Object> v = new LinkedHashMap<>(none);
            v.put(p.name(), "abc");
            out.add(make(in, url, "TYPE:" + p.name(), "EXCEPTION", "M", p.name() + "에 숫자가 아닌 값", "형식이 틀린 값을 거부하는지 확인", v, List.of(),
                    ApiExpect.REFUSED, "입력 오류로 거부한다 (HTTP 4xx). 서버 오류(HTTP 5xx)가 아니다", false));
        });
        in.params().stream().filter(p -> p.text() && "QUERY".equals(p.in()))
                .min(java.util.Comparator.comparingInt((Param p) -> p.name().toLowerCase().matches(".*(keyword|word|search|name).*") ? 0 : p.required() ? 2 : 1))
                .ifPresent(p -> {
                    Map<String, Object> v = new LinkedHashMap<>(none);
                    v.put(p.name(), "A".repeat(LONG));
                    out.add(make(in, url, "LONG:" + p.name(), "BOUNDARY", "L", p.name() + "에 매우 긴 값", LONG + "자를 넣어도 서버 오류 없이 처리하는지 확인", v,
                            List.of(), ApiExpect.NO_ERROR, "정상 처리하거나 입력 오류로 거부한다. 서버 오류(HTTP 5xx)가 아니다", false));
                });
        return out;
    }

    private static Spec.Case make(Input in, String url, String key, String type, String priority, String name, String purpose, Map<String, Object> input,
                                  List<String> required, String outcome, String expected, boolean anonymous) {
        Spec.Case c = new Spec.Case();
        c.setTcKey("U:API:" + key); // U: is kept when the scenario is generated again from a flow
        c.setTcType(type);
        c.setPriority(priority);
        c.setTcName(in.name() + " - " + name);
        c.setPurpose(purpose);
        c.setExpectedKind("EXCEPTION".equals(type) ? "NOT_REFLECTED" : "REFLECTED");
        c.setVerifyMethod("응답 확인");
        c.setExecChannel("API");
        Map<String, Object> target = new LinkedHashMap<>();
        target.put("method", in.method());
        target.put("url", url);
        target.put("expect", new LinkedHashMap<>(Map.of("outcome", outcome)));
        if (!required.isEmpty()) {
            target.put("required", required);
        }
        if (anonymous) {
            target.put("anonymous", true);
        }
        Spec.Step s = new Spec.Step();
        s.setActionKind("API_CALL");
        s.setActionDesc(in.method() + " " + url + " 호출" + (anonymous ? " (로그인하지 않음)" : ""));
        s.setTarget(target);
        if (!input.isEmpty()) {
            s.setInput(new LinkedHashMap<>(input));
        }
        s.setExpectedDesc(expected);
        c.getSteps().add(s);
        return c;
    }
}
