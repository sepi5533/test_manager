package com.testmanager.analyzer.exec;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.exec.engine.DataFitter;
import com.testmanager.analyzer.exec.engine.ExpectedJudge;
import com.testmanager.analyzer.testgen.sql.DataFitSqlTest;

/** FIT_QUERY against a fake DB: u2 has 3 documents in 2026, the login user "me" none until a row is copied. */
class DataFitterTest {

    boolean copied;
    final List<String> clones = new ArrayList<>();

    ExpectedJudge.Rows db(String sql, Map<String, Object> binds) {
        if (sql.startsWith("SELECT COUNT(*)")) {
            String user = binds.values().stream().filter(v -> List.of("me", "u2").contains(v)).map(String::valueOf).findFirst().orElse(null);
            String year = binds.values().stream().map(String::valueOf).filter(v -> v.matches("\\d{4}")).findFirst().orElse(null);
            int n = "u2".equals(user) ? 3 : "me".equals(user) && copied ? 1 : 0;
            if (year != null && !"2026".equals(year)) {
                n = 0;
            }
            if (binds.containsValue("zzz")) {
                n = 0;
            }
            return rows(List.of(String.valueOf(n)));
        }
        if (sql.startsWith("SELECT FIT_V")) {
            return sql.contains("TO_CHAR") ? rows(List.of("2026", "3")) : rows();
        }
        if (sql.contains(" AS V, COUNT(*)")) {
            return rows(List.of("u2", "3"));
        }
        if (sql.contains("FIT_RID")) {
            return rows(List.of("rid-old", "S0009", "u2", "C5"), List.of("rid-live", "S0001", "u2", "C3"));
        }
        return rows(List.of("S0001", "title"));
    }

    @SafeVarargs
    static ExpectedJudge.Rows rows(List<String>... r) {
        return new ExpectedJudge.Rows(List.of("C"), List.of(r));
    }

    Map<String, Object> spec() throws Exception {
        Map<String, Object> binds = new LinkedHashMap<>();
        binds.put("suserId", Map.of("login", true));
        binds.put("pageTy", Map.of("const", "WT"));
        binds.put("srchYy", Map.of("input", "year"));
        binds.put("kind", Map.of("input", "kind"));
        binds.put("keyword", Map.of("input", "keyword"));
        return Map.of("mode", "FIT_QUERY", "template", DataFitSqlTest.template(), "binds", binds);
    }

    DataFitter.Writer writer() {
        return new DataFitter.Writer() {
            @Override
            public ExpectedJudge.Rows query(String sql, Map<String, Object> binds, int cap) {
                return db(sql, binds);
            }

            @Override
            public Map<String, Object> cloneRow(String table, String rowid, String column, Object value) {
                clones.add(table + "." + column + "=" + value + "@" + rowid);
                copied = "rid-live".equals(rowid);
                return new LinkedHashMap<>(Map.of("table", table, "delete", "DELETE ..."));
            }

            @Override
            public void commit() {
            }

            @Override
            public void rollback() {
                copied = false;
            }
        };
    }

    @Test
    void inputsThatFindNothingMoveToValuesTheDataHas() throws Exception {
        DataFitter.Outcome o = DataFitter.fit(spec(), Map.of("year", "2023", "kind", "ALL", "keyword", "zzz"), "u2", (s, b, c) -> db(s, b), null);
        assertThat(o.status()).isEqualTo("PASS");
        assertThat(o.applied()).containsEntry("year", "2026").containsEntry("keyword", ""); // LIKE: emptied
        assertThat(o.applied()).doesNotContainKey("kind"); // ALL is no condition
        assertThat(o.created()).isEmpty();
    }

    @Test
    void inputsThatFindRowsStay() throws Exception {
        DataFitter.Outcome o = DataFitter.fit(spec(), Map.of("year", "2026"), "u2", (s, b, c) -> db(s, b), null);
        assertThat(o.status()).isEqualTo("PASS");
        assertThat(o.applied()).isEmpty();
        assertThat(o.message()).contains("3건");
    }

    @Test
    void withoutDataTheRowOfAnotherUserSeenInHisResultIsCopiedForTheLoginUser() throws Exception {
        DataFitter.Outcome none = DataFitter.fit(spec(), Map.of("year", "2023"), "me", (s, b, c) -> db(s, b), null);
        assertThat(none.status()).isEqualTo("WARN");
        assertThat(none.message()).contains("자동 생성이 꺼져");

        DataFitter.Outcome o = DataFitter.fit(spec(), Map.of("year", "2023"), "me", (s, b, c) -> db(s, b), writer());
        assertThat(o.status()).isEqualTo("PASS");
        assertThat(clones).first().isEqualTo("TB_SIGN_USER.USER_ID=me@rid-live"); // the row sharing values with u2's result first
        assertThat(o.created()).hasSize(1);
        assertThat(o.created().get(0)).containsEntry("table", "TB_SIGN_USER").containsEntry("copiedFrom", "u2");
        assertThat(o.applied()).containsEntry("year", "2026");
    }

    @Test
    void noLoginUserNoFit() throws Exception {
        DataFitter.Outcome o = DataFitter.fit(spec(), Map.of("year", "2023"), null, (s, b, c) -> db(s, b), writer());
        assertThat(o.status()).isEqualTo("SKIP");
        assertThat(clones).isEmpty();
    }
}
