package com.testmanager.analyzer.extract;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.testmanager.analyzer.FixtureAnalysis;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.model.MethodFact;

/** Entry points without a screen: jobs and start-up code by interface, event handlers by annotation, mail through a provider. */
class NoScreenEntryTest {

    @TempDir
    Path root;
    private FixtureAnalysis.Result result;

    @BeforeEach
    void analyze() throws Exception {
        write("BatchJob", "public interface BatchJob { String executableName(); void execute(); }");
        write("SyncJob", """
                import org.springframework.context.annotation.Profile;
                @Profile("customer-a")
                public class SyncJob implements BatchJob {
                    public String executableName() { return "sync"; }
                    public void execute() { }
                    public void execute(String day) { }
                }""");
        write("Warmup", """
                import org.springframework.boot.ApplicationArguments;
                import org.springframework.boot.ApplicationRunner;
                public class Warmup implements ApplicationRunner { public void run(ApplicationArguments args) { } }""");
        write("Listener", """
                import org.springframework.context.event.EventListener;
                import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
                public class Listener {
                    @EventListener @ConditionalOnProperty("x.on") public void on(String e) { }
                    public void plain() { }
                }""");
        write("Notifier", """
                import org.springframework.beans.factory.ObjectProvider;
                import org.springframework.mail.SimpleMailMessage;
                import org.springframework.mail.javamail.JavaMailSender;
                public class Notifier {
                    private final ObjectProvider<JavaMailSender> mail;
                    public Notifier(ObjectProvider<JavaMailSender> mail) { this.mail = mail; }
                    public void byVariable(SimpleMailMessage m) { var sender = mail.getObject(); sender.send(m); }
                    public void inOneLine(SimpleMailMessage m) { mail.getObject().send(m); }
                }""");
        AnalyzerProperties p = new AnalyzerProperties();
        Map<String, String> interfaces = new HashMap<>(p.getEntry().getInterfaces());
        interfaces.put("BatchJob#execute", "BATCH");
        result = FixtureAnalysis.analyze(root, new JavaFactExtractor.Settings(List.of(), interfaces, p.getEntry().getAnnotationTypes(),
                p.getExternal().getCalls(), 20000));
    }

    @Test
    void entriesComeFromInterfacesAndAnnotations() {
        assertThat(entry("SyncJob", "execute", 0)).isEqualTo("BATCH");
        assertThat(entry("SyncJob", "executableName", 0)).isNull();
        assertThat(entry("BatchJob", "execute", 0)).isNull(); // the declaration is not a job
        assertThat(entry("Warmup", "run", 1)).isEqualTo("STARTUP");
        assertThat(entry("Listener", "on", 1)).isEqualTo("EVENT");
        assertThat(entry("Listener", "plain", 0)).isNull();
    }

    @Test
    void runConditionsAreKept() {
        assertThat(method("SyncJob", "execute", 0).getRunCondition()).contains("@Profile", "customer-a");
        assertThat(method("Listener", "on", 1).getRunCondition()).contains("@ConditionalOnProperty");
        assertThat(method("Warmup", "run", 1).getRunCondition()).isNull();
    }

    @Test
    void mailSentThroughAProviderIsAMailCall() {
        for (String name : List.of("byVariable", "inOneLine")) {
            long id = method("Notifier", name, 1).getMethodId();
            assertThat(result.java().calls()).as(name).anyMatch(c -> c.getCallerMethodId() == id && "MAIL".equals(String.valueOf(c.getCallKind())));
        }
    }

    private String entry(String cls, String name, int params) {
        Object e = method(cls, name, params).getEntryType();
        return e == null ? null : e.toString();
    }

    private MethodFact method(String cls, String name, int params) {
        return result.java().methods().stream().filter(m -> m.getClassFqn().equals("com.ex." + cls) && m.getMethodName().equals(name)
                && m.getParams().size() == params).findFirst().orElseThrow();
    }

    private void write(String cls, String body) throws Exception {
        Path dir = Files.createDirectories(root.resolve("src/main/java/com/ex"));
        Files.writeString(dir.resolve(cls + ".java"), "package com.ex;\n" + body);
    }
}
