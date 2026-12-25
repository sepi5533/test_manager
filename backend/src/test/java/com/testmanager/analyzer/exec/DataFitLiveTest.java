package com.testmanager.analyzer.exec;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.exec.engine.DataFitter;
import com.testmanager.analyzer.exec.engine.DataSynth;
import com.testmanager.analyzer.exec.engine.DbVerifier;
import com.testmanager.analyzer.exec.engine.EnvRuntime;
import com.testmanager.analyzer.sql.DynamicSqlExpander;
import com.testmanager.analyzer.sql.SecureXmlReader;
import com.testmanager.analyzer.sql.XNode;

/** Manual check against a real target DB: TM_LIVE_FIT=read|write, TM_LIVE_DB_URL/USER/PW, TM_LIVE_MAPPER, TM_LIVE_LOGIN. */
class DataFitLiveTest {

    @Test
    void inboxOfTheLoginUser() throws Exception {
        String mode = System.getenv("TM_LIVE_FIT");
        Assumptions.assumeTrue(mode != null);
        String xml = Files.readString(Path.of(System.getenv("TM_LIVE_MAPPER")));
        XNode root = SecureXmlReader.parse(xml);
        String ns = root.attr("namespace");
        Map<String, XNode> frags = new HashMap<>();
        XNode stmt = null;
        for (XNode e : root.elements()) {
            if ("sql".equals(e.name())) {
                frags.put(ns + "." + e.attr("id"), e);
            }
            if ("inbox".equals(e.attr("id"))) {
                stmt = e;
            }
        }
        String tpl = new DynamicSqlExpander(frags, 8).template(stmt, ns);
        Map<String, Object> binds = new LinkedHashMap<>();
        binds.put("suserId", Map.of("login", true));
        binds.put("sanctnSttusCdId", Map.of("const", "COM_011_003"));
        binds.put("sanctnPageTy", Map.of("const", "WT"));
        binds.put("srchYy", Map.of("input", "year"));
        binds.put("sanctnKndId", Map.of("input", "kind"));
        binds.put("srchTy", Map.of("input", "field"));
        binds.put("srchWrd", Map.of("input", "keyword"));
        if (System.getenv("TM_LIVE_SQL") != null) {
            Map<String, Object> pp = new HashMap<>();
            pp.put("suserId", "U3Rb197e18e");
            pp.put("sanctnSttusCdId", "COM_011_003");
            pp.put("sanctnPageTy", "WT");
            pp.put("srchYy", "2023");
            var r = com.testmanager.analyzer.testgen.sql.MyBatisRenderer.render(tpl, pp);
            System.out.println("RENDERED\n" + r.sql() + "\nUNRES " + r.unresolved() + "\nBINDS " + r.binds());
            System.out.println("RELAXED\n" + com.testmanager.analyzer.testgen.sql.SqlRelaxer.relax(r.sql(), r.unresolved()));
        }
        Map<String, Object> spec = Map.of("mode", "FIT_QUERY", "template", tpl, "binds", binds);
        Map<String, Object> input = Map.of("year", "2023", "kind", "ALL", "field", "ALL", "keyword", "");
        EnvRuntime env = new EnvRuntime(1, "live", "http://x", List.of(), "NONE", Map.of(), null, null, List.of(), Map.of(), 30, "OWN",
                System.getenv("TM_LIVE_DB_URL"), System.getenv("TM_LIVE_DB_USER"), System.getenv("TM_LIVE_DB_PW"), null, 30, 500);
        try (DbVerifier db = new DbVerifier(env); DataSynth w = "write".equals(mode) ? new DataSynth(env) : null) {
            DataFitter.Outcome o = DataFitter.fit(spec, input, System.getenv("TM_LIVE_LOGIN"), db::probe, w);
            System.out.println("STATUS " + o.status());
            System.out.println("MESSAGE " + o.message());
            System.out.println("APPLIED " + o.applied());
            System.out.println("CREATED " + o.created());
            o.trace().forEach(t -> System.out.println("TRACE " + t));
        }
    }
}
