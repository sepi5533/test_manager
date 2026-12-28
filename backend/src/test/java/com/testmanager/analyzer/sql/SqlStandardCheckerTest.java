package com.testmanager.analyzer.sql;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.model.IssueCollector;
import com.testmanager.analyzer.model.SqlStmtFact;
import com.testmanager.analyzer.sql.SqlStandardChecker.Form;
import com.testmanager.analyzer.sql.SqlStandardChecker.Star;

class SqlStandardCheckerTest {

    private static List<Star> stars(String sql) {
        return SqlStandardChecker.selectStars(SqlNormalizer.normalize(sql));
    }

    private static void one(String sql, String text, Form form) {
        assertThat(stars(sql)).as(sql).containsExactly(new Star(text, form));
    }

    @Test
    void tableStars() {
        one("select * from TB_A where ID = #{id} for update", "*", Form.TABLE);
        one("SELECT /*+ INDEX(A) */ DISTINCT * FROM TB_A", "*", Form.TABLE);
        one("SELECT U.*, P.USER_NM FROM TB_U U LEFT JOIN TB_P P ON P.ID = U.ID", "U.*", Form.TABLE);
        one("SELECT P.USER_NM, U.* FROM TB_P P, (SELECT ID FROM TB_X) X JOIN TB_U AS U ON U.ID = P.ID", "U.*", Form.TABLE);
        one("SELECT TB_A.* FROM LCS.TB_A", "TB_A.*", Form.TABLE);
        one("INSERT INTO TB_H SELECT * FROM TB_A", "*", Form.TABLE);
        one("SELECT D.ID FROM (SELECT * FROM TB_D WHERE ID = #{id}) D", "*", Form.TABLE);
        one("SELECT * FROM (SELECT ID FROM TB_A) A, TB_B B", "*", Form.TABLE);
        one("SELECT (SELECT MAX(X) FROM TB_X) M, A.* FROM TB_A A", "A.*", Form.TABLE);
    }

    @Test
    void viewAndExistsStars() {
        one("SELECT * FROM (SELECT ROWNUM RN, A.ID FROM TB_A A) WHERE RN > 1", "*", Form.INLINE_VIEW);
        one("SELECT Q.* FROM ( SELECT A.ID FROM TB_A A ) Q ORDER BY Q.ID", "Q.*", Form.INLINE_VIEW);
        one("WITH W AS (SELECT ID FROM TB_A) SELECT * FROM W", "*", Form.INLINE_VIEW);
        one("WITH W (ID) AS (SELECT ID FROM TB_A) SELECT X.* FROM W X", "X.*", Form.INLINE_VIEW);
        one("SELECT ID FROM TB_A A WHERE EXISTS (SELECT * FROM TB_B WHERE ID = A.ID)", "*", Form.EXISTS);
        one("SELECT Z.* FROM TB_A A", "Z.*", Form.UNKNOWN);
    }

    @Test
    void everyStarIsReported() {
        assertThat(stars("SELECT T.*, C.* FROM TB_T T JOIN (SELECT ID FROM TB_C) C ON C.ID = T.ID"))
                .containsExactly(new Star("T.*", Form.TABLE), new Star("C.*", Form.INLINE_VIEW));
        assertThat(stars("SELECT * FROM TB_A UNION ALL SELECT * FROM (SELECT ID FROM TB_B)"))
                .containsExactly(new Star("*", Form.TABLE), new Star("*", Form.INLINE_VIEW));
    }

    @Test
    void notStars() {
        for (String sql : new String[] {"SELECT COUNT(*) FROM TB_A", "SELECT COUNT( * ) OVER () CNT, ID FROM TB_A",
                "SELECT PRICE * QTY AMT FROM TB_A", "SELECT A.PRICE*A.QTY, (A.X + 1) * 2 FROM TB_A A", "SELECT 2.*PRICE FROM TB_A",
                "SELECT ID /* SELECT * FROM TB_X */ FROM TB_A -- SELECT * \n", "SELECT 'SELECT * FROM T' TXT, 'it''s A.*' B FROM TB_A",
                "SELECT ${col} * 2 FROM TB_A", "UPDATE TB_A SET AMT = AMT * #{rate}", "DELETE FROM TB_A", ""}) {
            assertThat(stars(sql)).as(sql).isEmpty();
        }
        assertThat(SqlStandardChecker.selectStars(null)).isEmpty();
    }

    @Test
    void oneIssuePerStatementAndNoRowIsDropped() {
        IssueCollector issues = new IssueCollector(SqlStandardChecker.STAGE, Integer.MAX_VALUE);
        int n = SqlStandardChecker.check(List.of(stmt("a.B.bad", "SELECT T.*, C.* FROM TB_T T, (SELECT ID FROM TB_C) C"),
                stmt("a.B.good", "SELECT COUNT(*) FROM TB_T")), issues);
        assertThat(n).isEqualTo(1);
        assertThat(issues.issues()).singleElement().satisfies(i -> {
            assertThat(i.getStage()).isEqualTo("SQL_STANDARD");
            assertThat(i.getSeverity()).isEqualTo("ERROR");
            assertThat(i.getIssueCode()).isEqualTo("STD-SQL-001");
            assertThat(i.getTargetKey()).isEqualTo("a.B.bad");
            assertThat(i.getFilePath()).isEqualTo("B.xml");
            assertThat(i.getLineNo()).isEqualTo(7);
            assertThat(i.getMessage()).isEqualTo("SELECT * 사용 2곳 [테이블 직접 조회, 인라인 뷰·WITH 조회]: T.*, C.*");
        });
    }

    private static SqlStmtFact stmt(String key, String sql) {
        SqlStmtFact s = new SqlStmtFact();
        s.setSqlKey(key);
        s.setNormalizedSql(SqlNormalizer.normalize(sql));
        s.setFilePath("B.xml");
        s.setBeginLine(7);
        return s;
    }
}
