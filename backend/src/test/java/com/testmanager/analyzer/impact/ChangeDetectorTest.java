package com.testmanager.analyzer.impact;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.impact.ChangeDetector.Change;
import com.testmanager.analyzer.impact.ChangeDetector.MethodRow;
import com.testmanager.analyzer.impact.ChangeDetector.Snapshot;
import com.testmanager.analyzer.impact.ChangeDetector.SqlRow;
import com.testmanager.analyzer.impact.SourceFileHasher.SrcFile;

class ChangeDetectorTest {

    private static final String SVC = "src/main/java/a/OrderService.java";
    private static final String CTL = "src/main/java/a/OrderController.java";
    private static final String UTIL = "src/main/java/a/Util.java";
    private static final String MAPPER = "src/main/resources/mapper/Order.xml";

    private static SrcFile f(String path, String hash) {
        return new SrcFile(path, path.endsWith(".java") ? "JAVA" : path.endsWith(".tsx") ? "SCRIPT" : "XML",
                path.endsWith(".tsx") ? "FRONTEND" : "BACKEND", hash, 10, 10, null);
    }

    private static MethodRow m(long id, String key, String file, String body) {
        return m(id, key, file, body, null);
    }

    private static MethodRow m(long id, String key, String file, String body, String entry) {
        String cls = key.substring(0, key.indexOf('#'));
        String name = key.substring(key.indexOf('#') + 1, key.indexOf('('));
        String[] e = entry == null ? null : entry.split(" ");
        return new MethodRow(id, key, cls, name, file, 10, 20, e == null ? null : "REST", e == null ? null : e[0], e == null ? null : e[1], body);
    }

    private static Change one(List<Change> cs, String type, String changeType, String keyPart) {
        return cs.stream().filter(c -> c.objType().equals(type) && c.changeType().equals(changeType) && c.objKey().contains(keyPart))
                .findFirst().orElseThrow(() -> new AssertionError(type + " " + changeType + " " + keyPart + " not in " + cs));
    }

    @Test
    void methodsEntriesSqlAndFilesAgainstTheBaseRun() {
        Snapshot base = new Snapshot(
                List.of(f(SVC, "s1"), f(CTL, "c1"), f(UTIL, "u1"), f(MAPPER, "x1"), f("src/main/java/a/Gone.java", "g1")),
                List.of(m(1, "a.OrderService#save(a.Order)", SVC, "b-save"),
                        m(2, "a.OrderService#find(long)", SVC, "b-find"),
                        m(3, "a.OrderController#list()", CTL, "b-list", "GET /orders"),
                        m(4, "a.OrderController#cancel(long)", CTL, "b-cancel", "POST /orders/cancel"),
                        m(5, "a.Util#fmt(java.lang.String)", UTIL, "b-fmt"),
                        m(6, "a.Gone#old()", "src/main/java/a/Gone.java", "b-old", "GET /old"),
                        m(7, "a.OrderService#total(long)", SVC, "b-total")),
                List.of(new SqlRow(11, "order.insert", "INSERT", MAPPER, 1, 5, "n-ins", "r-ins"),
                        new SqlRow(12, "order.select", "SELECT", MAPPER, 6, 9, "n-sel", "r-sel"),
                        new SqlRow(13, "order.delete", "DELETE", MAPPER, 10, 12, "n-del", "r-del")));
        Snapshot cur = new Snapshot(
                List.of(f(SVC, "s2"), f(CTL, "c2"), f(UTIL, "u1"), f(MAPPER, "x2"), f("src/main/java/b/Moved.java", "m1"),
                        f("web/src/Page.tsx", "p1")),
                List.of(m(101, "a.OrderService#save(a.Order)", SVC, "b-save2"),                         // body changed
                        m(102, "a.OrderService#find(long,boolean)", SVC, "b-find2"),                     // signature changed
                        m(103, "a.OrderController#list()", CTL, "b-list", "GET /orders/all"),            // URL changed
                        m(104, "a.OrderController#cancel(long)", CTL, "b-cancel", "POST /orders/cancel"),
                        m(105, "a.Util#fmt(java.lang.String)", UTIL, "b-fmt-analyzer"),                  // file unchanged
                        m(106, "b.Moved#total(long)", "src/main/java/b/Moved.java", "b-total"),          // moved
                        m(107, "a.OrderService#audit()", SVC, "b-audit")),                               // added
                List.of(new SqlRow(111, "order.insert", "INSERT", MAPPER, 1, 5, "n-ins2", "r-ins2"),
                        new SqlRow(112, "order.select", "SELECT", MAPPER, 6, 9, "n-sel", "r-sel-spaces"),
                        new SqlRow(114, "order.update", "UPDATE", MAPPER, 13, 15, "n-upd", "r-upd")));

        List<Change> cs = ChangeDetector.detect(base, cur);

        Change save = one(cs, "METHOD", "MODIFIED", "#save(");
        assertThat(save.objId()).isEqualTo(101L);
        assertThat(save.baseObjId()).isEqualTo(1L);
        assertThat(save.objName()).isEqualTo("OrderService.save(Order)");
        assertThat(save.origin()).isEqualTo("SOURCE");

        Change sig = one(cs, "METHOD", "SIGNATURE_CHANGED", "#find(");
        assertThat(sig.detail()).contains("(long)").contains("(long,boolean)");

        Change url = one(cs, "ENTRY", "ENTRY_CHANGED", "#list(");
        assertThat(url.detail()).startsWith("GET /orders → GET /orders/all");

        assertThat(one(cs, "METHOD", "MODIFIED", "Util#fmt").origin()).isEqualTo("ANALYZER");
        assertThat(one(cs, "METHOD", "MOVED", "Moved#total").baseObjId()).isEqualTo(7L);
        one(cs, "METHOD", "ADDED", "#audit(");
        one(cs, "METHOD", "REMOVED", "Gone#old");
        assertThat(one(cs, "ENTRY", "REMOVED", "Gone#old").objName()).isEqualTo("GET /old");
        assertThat(cs).noneMatch(c -> c.objKey().contains("#cancel("));

        one(cs, "SQL", "MODIFIED", "order.insert");
        one(cs, "SQL", "ADDED", "order.update");
        one(cs, "SQL", "REMOVED", "order.delete");
        assertThat(cs).noneMatch(c -> c.objKey().equals("order.select")); // whitespace only: same normalized SQL

        one(cs, "FILE", "MODIFIED", SVC);
        one(cs, "FILE", "REMOVED", "Gone.java");
        assertThat(one(cs, "FILE", "ADDED", "Page.tsx").domain()).isEqualTo("FRONTEND");
        assertThat(cs).noneMatch(c -> c.objType().equals("FILE") && c.objKey().equals(UTIL));
        // OrderController changed only in an entry URL (an ENTRY change), so no class level change for it
        assertThat(cs).noneMatch(c -> c.objType().equals("CLASS"));

        Map<String, Object> sum = ChangeDetector.summary(cs);
        assertThat(sum.get("total")).isEqualTo(cs.size());
        assertThat(sum.get("analyzerOnly")).isEqualTo(1);
    }

    @Test
    void classLevelSettingsAndRunsWithoutFileHashes() {
        SrcFile yml1 = new SrcFile("src/main/resources/application.yml", "CONFIG", "BACKEND", "y1", 1, 1,
                Map.of("server.port", "aaa", "app.timeout", "bbb", "app.old", "ccc"));
        SrcFile yml2 = new SrcFile("src/main/resources/application.yml", "CONFIG", "BACKEND", "y2", 1, 1,
                Map.of("server.port", "aaa", "app.timeout", "zzz", "app.new", "ddd"));
        Snapshot base = new Snapshot(List.of(f(SVC, "s1"), yml1), List.of(m(1, "a.OrderService#save(a.Order)", SVC, "b")), List.of());
        Snapshot cur = new Snapshot(List.of(f(SVC, "s2"), yml2), List.of(m(2, "a.OrderService#save(a.Order)", SVC, "b")), List.of());

        List<Change> cs = ChangeDetector.detect(base, cur);
        assertThat(one(cs, "CLASS", "CLASS_LEVEL", SVC).objName()).isEqualTo("OrderService");
        one(cs, "CONFIG", "MODIFIED", "#app.timeout");
        one(cs, "CONFIG", "ADDED", "#app.new");
        one(cs, "CONFIG", "REMOVED", "#app.old");
        assertThat(cs).noneMatch(c -> c.objKey().endsWith("#server.port"));

        // base RUN analyzed before change detection: no file level changes, every method change counts as a source change
        Snapshot older = new Snapshot(null, List.of(m(1, "a.OrderService#save(a.Order)", SVC, "b-old")), List.of());
        List<Change> cs2 = ChangeDetector.detect(older, cur);
        assertThat(cs2).extracting(Change::objType).containsExactly("METHOD");
        assertThat(cs2.get(0).origin()).isEqualTo("SOURCE");
    }

    @Test
    void sameSourcesTwiceGiveNoChanges() {
        Snapshot s = new Snapshot(List.of(f(SVC, "s1")), List.of(m(1, "a.OrderService#save(a.Order)", SVC, "b", "POST /orders")),
                List.of(new SqlRow(11, "order.insert", "INSERT", MAPPER, 1, 5, "n", "r")));
        Snapshot again = new Snapshot(List.of(f(SVC, "s1")), List.of(m(9, "a.OrderService#save(a.Order)", SVC, "b", "POST /orders")),
                List.of(new SqlRow(19, "order.insert", "INSERT", MAPPER, 1, 5, "n", "r")));
        assertThat(ChangeDetector.detect(s, again)).isEmpty();
    }
}
