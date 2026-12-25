package com.testmanager.analyzer.extract;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.testmanager.analyzer.FixtureAnalysis;
import com.testmanager.analyzer.impact.ChangeDetector;
import com.testmanager.analyzer.impact.ChangeDetector.Change;
import com.testmanager.analyzer.impact.SourceFileHasher.SrcFile;
import com.testmanager.analyzer.model.MemberRefFact;
import com.testmanager.analyzer.model.MethodFact;

/** Member level impact: member uses in method bodies (TB_MEMBER_REF) and member keys of a file (change detection). */
class MemberLevelTest {

    private static final String CALLBACK = """
            package p;
            import java.util.Map;
            public class Callback {
                public static final String DONE = "%s";
                record Request(String kind, String id, Map<String, String> business, String state, boolean binding, String actor%s) {
                }
                enum Status { OPEN, CLOSED }
                private final Repo repo;
                public Callback(Repo repo) { this.repo = repo; }
                public String kindOf(Request r) { return r.kind(); }
                public Request make() { return new Request("k", "i", Map.of(), "s", true, "a"%s); }
                public String done() { return DONE; }
                public boolean open(Status s) { return s == Status.OPEN; }
                public void save() { repo.save(); }
                public java.util.function.Function<Request, String> actorOf() { return Request::actor; }
                public int local() { String DONE = "x"; return DONE.length(); }
            }
            """;

    private static FixtureAnalysis.Result analyze(Path dir, String done, String extraComponent, String extraArg) throws Exception {
        write(dir, "p/Callback.java", CALLBACK.formatted(done, extraComponent, extraArg));
        write(dir, "p/Repo.java", "package p;\npublic class Repo { public void save() { } }\n");
        write(dir, "p/Other.java", """
                package p;
                class Other {
                    String use() { return Callback.DONE + new Callback.Request("k", "i", null, "s", false, "a").id(); }
                }
                """);
        return FixtureAnalysis.analyze(dir, List.of());
    }

    private static void write(Path dir, String rel, String text) throws Exception {
        Path f = dir.resolve("src/main/java/" + rel);
        Files.createDirectories(f.getParent());
        Files.writeString(f, text);
    }

    private static List<String> refsOf(FixtureAnalysis.Result r, String methodName) {
        long id = r.java().methods().stream().filter(m -> m.getMethodName().equals(methodName)).mapToLong(MethodFact::getMethodId)
                .findFirst().orElseThrow();
        List<String> out = new ArrayList<>();
        for (MemberRefFact f : r.java().refs()) {
            if (f.getMethodId() == id) {
                out.add(f.getRefKind() + " " + f.getTargetType() + " " + f.getMemberName() + (f.getArgCount() == null ? "" : "/" + f.getArgCount()));
            }
        }
        return out;
    }

    @Test
    void methodBodiesRecordConstructorCallsFieldsConstantsAndMethodReferences(@TempDir Path dir) throws Exception {
        FixtureAnalysis.Result r = analyze(dir, "D", "", "");

        assertThat(refsOf(r, "make")).containsExactly("NEW p.Callback.Request <init>/6");
        assertThat(refsOf(r, "done")).containsExactly("FIELD p.Callback DONE");
        assertThat(refsOf(r, "open")).containsExactly("FIELD p.Callback.Status OPEN");
        assertThat(refsOf(r, "save")).containsExactly("FIELD p.Callback repo");
        assertThat(refsOf(r, "actorOf")).containsExactly("MREF p.Callback.Request actor");
        assertThat(refsOf(r, "use")).containsExactlyInAnyOrder("FIELD p.Callback DONE", "NEW p.Callback.Request <init>/6");
        assertThat(refsOf(r, "kindOf")).isEmpty(); // r.kind() is a call (TB_METHOD_CALL)
        assertThat(refsOf(r, "local")).isEmpty(); // a local variable hides the constant
    }

    private static SrcFile file(FixtureAnalysis.Result r, String hash) {
        Map<String, String> keys = MemberFingerprint.of(r.java().types()).get("src/main/java/p/Callback.java");
        assertThat(keys).isNotNull();
        return new SrcFile("src/main/java/p/Callback.java", "JAVA", "BACKEND", hash, 1, 1, keys);
    }

    private static List<String> diff(SrcFile a, SrcFile b) {
        List<Change> out = new ArrayList<>();
        ChangeDetector.members(a, b, out);
        return out.stream().map(c -> c.changeType() + " " + c.objKey()).toList();
    }

    @Test
    void oneAddedRecordComponentIsOneMemberChange(@TempDir Path a, @TempDir Path b) throws Exception {
        SrcFile before = file(analyze(a, "D", "", ""), "h1");
        SrcFile after = file(analyze(b, "D", ", String desc", ", \"d\""), "h2");

        assertThat(diff(before, after)).containsExactly("ADDED COMP|p.Callback.Request|desc");
    }

    @Test
    void constantValueChangeIsOneFieldChange(@TempDir Path a, @TempDir Path b) throws Exception {
        SrcFile before = file(analyze(a, "D", "", ""), "h1");
        SrcFile after = file(analyze(b, "E", "", ""), "h2");

        assertThat(diff(before, after)).containsExactly("MODIFIED FIELD|p.Callback|DONE");
    }

    @Test
    void commentsAndFormattingAreNoMemberChange(@TempDir Path a, @TempDir Path b) throws Exception {
        SrcFile before = file(analyze(a, "D", "", ""), "h1");
        FixtureAnalysis.Result r = analyze(b, "D", "", "");
        Path f = b.resolve("src/main/java/p/Callback.java");
        Files.writeString(f, Files.readString(f).replace("public static final String DONE", "/** done */\n    public  static final String   DONE"));
        SrcFile after = file(FixtureAnalysis.analyze(b, List.of()), "h2");

        assertThat(r).isNotNull();
        assertThat(diff(before, after)).isEmpty();
    }
}
