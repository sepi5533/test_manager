package com.testmanager.analyzer.exec.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.testmanager.analyzer.config.AnalyzerProperties;

/** Real JUnit runs of a small target compiled here. */
class UnitRunnerTest {

    @TempDir
    static Path dir;
    static UnitRunner runner;
    static List<String> libs;

    @BeforeAll
    static void target() throws Exception {
        Path src = Files.createDirectories(dir.resolve("p/src/main/java/demo"));
        Files.writeString(src.resolve("Svc.java"), """
                package demo;
                import java.util.*;
                public class Svc {
                    public interface Dao { List<Map<String, Object>> rows(String id); int save(String id); }
                    public record Row(String id, String userName, java.math.BigDecimal score, Map<String, Object> more) {}
                    private final Dao dao;
                    public Svc(Dao dao) { this.dao = dao; }
                    static int twice(int n) { return n * 2; }
                    public List<Row> list(String id) {
                        return dao.rows(id).stream().map(r -> new Row((String) r.get("ID"), "홍길동", new java.math.BigDecimal("90"), new LinkedHashMap<>(Map.of("k", 1)))).toList();
                    }
                    public void save(String id) { if (id.isEmpty()) throw new IllegalArgumentException("빈 값"); dao.save(id); }
                    public Set<String> set() { dao.rows(Map.of("b", 1, "a", 2, "c", 3).toString().length() + ""); return Set.of("b", "a", "c"); }
                    public String env() { return String.valueOf(System.getenv("TM_SECRET_FOR_TEST")) + System.getenv().keySet().stream().filter(k -> k.contains("DB") || k.contains("KEY")).toList(); }
                }
                """);
        // stands for Spring's mail client, which this project does not have
        Path mail = Files.createDirectories(dir.resolve("p/src/main/java/org/springframework/mail/javamail"));
        Files.writeString(mail.resolve("JavaMailSender.java"), "package org.springframework.mail.javamail; public interface JavaMailSender { void send(String to, String raw) throws Exception; }");
        Files.writeString(mail.resolve("JavaMailSenderImpl.java"), """
                package org.springframework.mail.javamail;
                import java.io.*;
                import java.net.Socket;
                public class JavaMailSenderImpl implements JavaMailSender {
                    private String host; private int port;
                    public void setHost(String h) { host = h; }
                    public void setPort(int p) { port = p; }
                    public void setJavaMailProperties(java.util.Properties p) { }
                    public void send(String to, String raw) throws Exception {
                        try (Socket s = new Socket(host, port)) {
                            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
                            in.readLine();
                            for (String c : new String[] {"HELO x", "MAIL FROM:<tm.from@example.com>", "RCPT TO:<" + to + ">", "DATA", raw + "\\r\\n.", "QUIT"}) {
                                s.getOutputStream().write((c + "\\r\\n").getBytes("UTF-8"));
                                String a = in.readLine();
                                if (a.startsWith("5")) throw new IOException(a + " at port " + port);
                            }
                        }
                    }
                }
                """);
        Files.writeString(src.resolve("Notice.java"), """
                package demo;
                import java.util.*;
                import org.springframework.mail.javamail.JavaMailSender;
                public class Notice {
                    public interface ObjectProvider<T> { T getObject(); boolean has(); }
                    public interface Log { int add(Map<String, Object> row); }
                    public record Batch(List<Map<String, Object>> rows) {}
                    private final ObjectProvider<JavaMailSender> mail; private final Log log; private final boolean enabled;
                    public Notice(ObjectProvider<JavaMailSender> mail, Log log, boolean enabled) { this.mail = mail; this.log = log; this.enabled = enabled; }
                    public void send(Batch batch) {
                        for (Map<String, Object> r : batch.rows()) {
                            String channel = (String) r.get("sendCd");
                            String result = "OK";
                            try {
                                if (enabled && channel.equals("C_1")) {
                                    String b64 = Base64.getEncoder().encodeToString(((String) r.get("titleTx")).getBytes("UTF-8"));
                                    mail.getObject().send((String) r.get("rcverEmail"), "From: =?UTF-8?Q?=EC=95=8C=EB=A6=BC_a?= <tm.from@example.com>\\r\\nTo: tm\\r\\nSubject: =?UTF-8?B?" + b64
                                            + "?=\\r\\nContent-Type: text/html; charset=UTF-8\\r\\nContent-Transfer-Encoding: base64\\r\\n\\r\\n" + Base64.getMimeEncoder().encodeToString(((String) r.get("bodyTx")).getBytes("UTF-8")));
                                } else if (channel.equals("C_0")) { result = "SMS"; }
                            } catch (Exception e) { result = "FAIL " + e.getMessage(); }
                            log.add(new HashMap<>(Map.of("result", result, "rcverEmail", r.get("rcverEmail"))));
                        }
                    }
                }
                """);
        Files.writeString(src.resolve("Link.java"), """
                package demo;
                import java.net.URI;
                import java.net.http.*;
                public class Link {
                    private final HttpClient client; private final String linkUrl;
                    public Link(HttpClient client, String linkUrl) { this.client = client; this.linkUrl = linkUrl; }
                    public String ask(String id) throws Exception {
                        HttpResponse<String> r = client.send(HttpRequest.newBuilder(URI.create(linkUrl + "/user?id=" + id)).POST(HttpRequest.BodyPublishers.ofString("가")).build(), HttpResponse.BodyHandlers.ofString());
                        if (r.statusCode() != 200) throw new IllegalStateException("응답 " + r.statusCode());
                        return r.body();
                    }
                }
                """);
        Path classes = Files.createDirectories(dir.resolve("p/target/classes"));
        assertThat(javax.tools.ToolProvider.getSystemJavaCompiler().run(null, null, null, "-encoding", "UTF-8", "-parameters", "-d", classes.toString(), src.resolve("Svc.java").toString(),
                src.resolve("Notice.java").toString(), src.resolve("Link.java").toString(), mail.resolve("JavaMailSender.java").toString(), mail.resolve("JavaMailSenderImpl.java").toString())).isZero();
        AnalyzerProperties props = new AnalyzerProperties();
        props.setWorkspaceDir(dir.resolve("work").toString());
        runner = new UnitRunner(props);
        String cp = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
        libs = Arrays.stream(cp.split(java.util.regex.Pattern.quote(File.pathSeparator))).filter(e -> e.matches(".*(junit|mockito|byte-buddy|objenesis|opentest4j|apiguardian|jspecify).*\\.jar")).collect(Collectors.toList());
    }

    private static UnitCase call(String id, String method, Map<String, Object> args, Map<String, Object> stubs, List<String> ignore, Map<String, Object> expect) {
        return new UnitCase(id, id, "demo.Svc", method, args.keySet().stream().map(k -> new UnitCase.Param(args.get(k) instanceof Integer ? "int" : "String", k)).toList(), args, false,
                stubs, Map.of(), List.of("ID"), ignore, Map.of(), expect);
    }

    private static Map<String, Object> m(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    @Test
    @SuppressWarnings("unchecked")
    void comparesItemByItemAndFindsEveryWrongExpectation() throws Exception {
        Map<String, Object> row = m("id", "TM_ID", "userName", "홍길동", "score", 90, "more", m("k", 1));
        Map<String, Object> wrong = m("id", "X", "userName", "홍길동", "score", "90", "more", m());
        List<UnitCase> cases = List.of(
                call("ok", "list", m("id", "A"), Map.of(), List.of(), m("return", List.of(row), "calls", List.of("Dao.rows(\"A\")"))),
                call("bad", "list", m("id", "A"), Map.of(), List.of(), m("return", List.of(wrong, wrong), "calls", List.of())),
                call("skip", "list", m("id", "A"), Map.of(), List.of("return[*].id"), m("return", List.of(m("id", "X", "userName", "홍길동", "score", 90.0, "more", m("k", 1))))),
                call("stub", "list", m("id", "A"), m("Dao.rows", List.of()), List.of(), m("return", List.of())),
                call("thrown", "save", m("id", ""), Map.of(), List.of(), m("throws", m("type", "IllegalArgumentException", "message", "빈 값"), "calls", List.of())),
                call("isStatic", "twice", m("n", 4), Map.of(), List.of(), m("return", 8)),
                call("set", "set", m(), Map.of(), List.of(), m("return", List.of("a", "b", "c"))),
                call("none", "nothing", m("n", 4), Map.of(), List.of(), m("return", 8)),
                call("env", "env", m(), Map.of(), List.of(), m("return", "null[]")));
        Map<String, Object> r = runner.run(dir.resolve("p"), libs, cases, k -> k.equalsIgnoreCase("userName"), dir.resolve("out"));
        Map<String, Map<String, Object>> by = new LinkedHashMap<>();
        ((List<Map<String, Object>>) r.get("cases")).forEach(c -> by.put((String) c.get("id"), c));

        for (String ok : List.of("ok", "skip", "stub", "thrown", "isStatic", "env", "set")) {
            assertThat(by.get(ok).get("status")).as(ok + " " + by.get(ok)).isEqualTo("SUCCESSFUL");
        }
        assertThat((List<String>) by.get("bad").get("mismatch")).containsExactlyInAnyOrder("return 건수", "return[0].id", "return[0].score", "return[0].more", "return[0].more.k",
                "return[1].id", "return[1].userName", "return[1].score", "return[1].more", "calls 건수", "calls[0]");
        assertThat((String) by.get("none").get("setupError")).contains("찾지 못함");
        String stored = Files.readString(dir.resolve("out/result.json"));
        assertThat(stored).doesNotContain("홍길동").contains("****");
        assertThat(Files.readString(dir.resolve("out/junit.xml"))).contains("tests=\"9\" failures=\"2\"");
        assertThat(dir.resolve("out/GeneratedTest.java")).exists();
        try (var left = Files.list(dir.resolve("work/unit"))) {
            assertThat(left.map(p -> p.getFileName().toString()).toList()).allMatch(n -> n.startsWith("h-"));
        }
    }

    /** Drafts of a method that sends mail: the way to a delivery is found, and each refusal of the server is told apart. */
    @Test
    void findsTheInputThatSendsAndTheAnswersOfTheOtherSide() {
        String code = """
                String channel = (String) r.get("sendCd"); if (enabled && channel.equals("C_1")) { r.get("titleTx"); r.get("bodyTx"); r.get("rcverEmail"); }
                else if (channel.equals("C_0")) {} log.put("resultCd", "x");
                """.replace("channel.equals(\"C_1\")", "\"C_0\".equals(channel) || channel.equals(\"C_1\")");
        com.testmanager.analyzer.target.OutsideCasesProbe.Result p = com.testmanager.analyzer.target.OutsideCasesProbe.of("MAIL", "demo.Notice", "send",
                List.of(new UnitCase.Param("Batch", "batch")), code, cases -> run(cases, "m"));
        Map<String, Map<String, Object>> by = p.ran();

        Map<String, Object> mail = first(by.get("NORMAL"), "sent");
        assertThat(mail).containsEntry("result", "받음").containsEntry("toEmail", List.of("tm.rcveremail@example.com")).containsEntry("subject", "TM_titleTx").containsEntry("body", "TM_bodyTx")
                .containsEntry("fromUserName", "알림 a").containsEntry("contentType", "text/html");
        assertThat(first(by.get("NORMAL"), "calls")).containsEntry("method", "Log.add").containsEntry("args", List.of(m("result", "OK", "rcverEmail", "tm.rcveremail@example.com")));
        assertThat(sent(by.get("SUBJECT_TEXT")).get(0).get("subject").toString()).startsWith("[TM] 한글 제목 & <특수>");
        assertThat(sent(by.get("BODY_TEXT")).get(0).get("body")).isEqualTo("<p>TM 한글 본문 &amp; <b>굵게</b></p>\n.\n둘째 줄");
        assertThat(sent(by.get("ONE_REJECTED")).stream().map(x -> x.get("result")).toList()).containsExactly("수신자 거부", "받음");
        assertThat(sent(by.get("REJECT_DATA")).get(0)).containsEntry("result", "내용 거부");
        assertThat(sent(by.get("DOWN"))).isEmpty();
        assertThat(by.get("REJECT_TO").get("actual").toString()).contains("FAIL 550").contains("(포트)");
        assertThat(sent(by.get("FLAG:enabled"))).isEmpty();
        assertThat(sent(by.get("CODE:sendCd:C_0"))).isEmpty();
        assertThat(sent(by.get("NOBODY"))).isEmpty();
        assertThat(by.get("SERVICE:Log.add").get("actual").toString()).contains("TM 오류");
    }

    @Test
    void answersInPlaceOfAnHttpSystem() {
        com.testmanager.analyzer.target.OutsideCasesProbe.Result p = com.testmanager.analyzer.target.OutsideCasesProbe.of("HTTP", "demo.Link", "ask",
                List.of(new UnitCase.Param("String", "id")), "", cases -> run(cases.stream().filter(c -> !"SILENT".equals(c.outside().get("mode"))).toList(), "h"));
        Map<String, Map<String, Object>> by = p.ran();
        assertThat(first(by.get("NORMAL"), "sent")).containsEntry("method", "POST").containsEntry("path", "/user").containsEntry("query", "id=TM_id").containsEntry("body", "가");
        assertThat(by.get("NORMAL").get("actual").toString()).contains("return={}");
        assertThat(by.get("HTTP_500").get("actual").toString()).contains("응답 500");
        assertThat(by.get("DOWN").get("actual").toString()).contains("ConnectException");
    }

    @Test
    void hidesPeopleButNotMadeUpValues() {
        assertThat(UnitRunner.made("\"tm.a@example.com\"")).isTrue();
        assertThat(UnitRunner.made("TM_userNm")).isTrue();
        for (String real : List.of("홍길동", "a@example.com.kr", "a@corp.com", "x TM_1", "TM_1\n홍길동")) {
            assertThat(UnitRunner.made(real)).as(real).isFalse();
        }
    }

    @Test
    void showsHowManyEvenWhenTheValuesAreHidden() {
        Map<String, Object> count = m("path", "sent[0].toEmail 건수", "want", "1", "got", "2");
        Map<String, Object> value = m("path", "sent[0].toEmail[0]", "want", "a@corp.com", "got", "(없음)");
        UnitRunner.mask(m("cases", List.of(m("diff", List.of(count, value)))), k -> k.equals("toEmail"));
        assertThat(count).containsEntry("want", "1");
        assertThat(value).containsEntry("want", "****").containsEntry("got", "(없음)");
    }

    private static Map<String, Map<String, Object>> run(List<UnitCase> cases, String out) {
        Map<String, Map<String, Object>> by = new LinkedHashMap<>();
        for (Object o : (List<?>) runner.run(dir.resolve("p"), libs, cases, k -> false, dir.resolve("out-" + out)).get("cases")) {
            by.put(String.valueOf(map(o).get("id")), map(o));
        }
        return by;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> sent(Map<String, Object> run) {
        return (List<Map<String, Object>>) map(run.get("actual")).get("sent");
    }

    private static Map<String, Object> first(Map<String, Object> run, String part) {
        return map(((List<?>) map(run.get("actual")).get(part)).get(0));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object o) {
        return (Map<String, Object>) o;
    }

    @Test
    void saysWhyItCannotRun() {
        assertThatThrownBy(() -> runner.run(dir, libs, List.of(), k -> false, dir.resolve("o2"))).isInstanceOf(UnitRunner.Unavailable.class).hasMessageContaining("컴파일된 클래스가 없음");
        assertThatThrownBy(() -> runner.run(dir.resolve("p"), List.of("x.jar"), List.of(), k -> false, dir.resolve("o3"))).hasMessageContaining("JUnit 5와 Mockito");
    }
}
