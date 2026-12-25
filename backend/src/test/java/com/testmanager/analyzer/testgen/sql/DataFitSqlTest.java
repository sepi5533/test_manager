package com.testmanager.analyzer.testgen.sql;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.sql.DynamicSqlExpander;
import com.testmanager.analyzer.sql.SecureXmlReader;
import com.testmanager.analyzer.sql.XNode;

/** MyBatis template → rendered SQL → relaxed / probing queries (data fitting of query TCs). */
public class DataFitSqlTest {

    static final String MAPPER = """
            <mapper namespace="app.Inbox">
              <sql id="who">
                SELECT SANCTN_ID, STTUS FROM TB_SIGN_USER WHERE USER_ID = #{suserId}
                UNION
                SELECT SANCTN_ID, '' STTUS FROM TB_SIGN_VIEWER WHERE VIEWER_ID = #{suserId}
              </sql>
              <select id="inbox" resultType="map">
                SELECT A.SANCTN_ID, A.TITLE
                  FROM TB_SIGN A
                 INNER JOIN (<include refid="who"/>) T ON A.SANCTN_ID = T.SANCTN_ID
                 WHERE A.STTUS NOT IN ('01', '02')
                <if test=' srchYy != null and srchYy != "" '>
                   AND TO_CHAR(A.UPD_DT, 'YYYY') = #{srchYy}
                </if>
                <if test="kind != null and kind != ''">AND A.KIND = #{kind}</if>
                <if test="keyword != null and keyword != ''">
                  <choose>
                    <when test="field == 'sj'">AND A.TITLE LIKE '%' || #{keyword} || '%'</when>
                    <otherwise>AND A.DOC_NO LIKE '%' || #{keyword} || '%'</otherwise>
                  </choose>
                </if>
                <if test='pageTy == "WT"'>AND T.STTUS = 'C3'</if>
                   AND A.KIND IN <foreach collection="supportedKinds" item="k" open="(" separator="," close=")">#{k}</foreach>
                 ORDER BY A.UPD_DT DESC
                OFFSET #{offset} ROWS FETCH NEXT #{limit} ROWS ONLY
              </select>
            </mapper>
            """;

    public static String template() throws Exception {
        XNode root = SecureXmlReader.parse(MAPPER);
        Map<String, XNode> frags = new HashMap<>();
        XNode stmt = null;
        for (XNode e : root.elements()) {
            if ("sql".equals(e.name())) {
                frags.put("app.Inbox." + e.attr("id"), e);
            } else {
                stmt = e;
            }
        }
        return new DynamicSqlExpander(frags, 8).template(stmt, "app.Inbox");
    }

    @Test
    void templateInlinesIncludesAndKeepsTheDynamicTags() throws Exception {
        String t = template();
        assertThat(t).startsWith("<select").contains("TB_SIGN_VIEWER").contains("<if test=").contains("<foreach").doesNotContain("<include");
        assertThat(MyBatisRenderer.parameters(t)).contains("suserId", "srchYy", "kind", "keyword", "field", "pageTy", "supportedKinds", "offset", "limit");
    }

    @Test
    void rendersLikeMyBatisAndLeavesUnknownValuesUnresolved() throws Exception {
        Map<String, Object> p = new HashMap<>();
        p.put("suserId", "u1");
        p.put("srchYy", "2023");
        p.put("keyword", "abc");
        p.put("field", "sj");
        p.put("pageTy", "WT");
        MyBatisRenderer.Rendered r = MyBatisRenderer.render(template(), p);
        assertThat(r.sql()).contains("TO_CHAR(A.UPD_DT, 'YYYY') = :").contains("A.TITLE LIKE").doesNotContain("A.DOC_NO LIKE")
                .doesNotContain("A.KIND = :").contains("T.STTUS = 'C3'");
        assertThat(r.bindsOf("suserId")).hasSize(2);
        assertThat(r.binds().get(r.bindsOf("srchYy").iterator().next())).isEqualTo("2023");
        // supportedKinds / offset / limit are not known: unresolved
        assertThat(r.unresolved()).hasSize(3);

        p.put("pageTy", "XX");
        p.put("srchYy", "");
        r = MyBatisRenderer.render(template(), p);
        assertThat(r.sql()).doesNotContain("'C3'").doesNotContain("TO_CHAR(A.UPD_DT");
    }

    @Test
    void ognlSubset() {
        Map<String, Object> v = Map.of("a", "x", "n", 3, "list", List.of(1, 2));
        java.util.function.Function<String, Object> f = v::get;
        assertThat(MyBatisRenderer.Ognl.truth(MyBatisRenderer.Ognl.eval("a != null and a != ''", f))).isTrue();
        assertThat(MyBatisRenderer.Ognl.truth(MyBatisRenderer.Ognl.eval("b != null and b != ''", f))).isFalse();
        assertThat(MyBatisRenderer.Ognl.truth(MyBatisRenderer.Ognl.eval("a == 'x' && n gt 2", f))).isTrue();
        assertThat(MyBatisRenderer.Ognl.truth(MyBatisRenderer.Ognl.eval("list != null and list.size() > 0", f))).isTrue();
        assertThat(MyBatisRenderer.Ognl.truth(MyBatisRenderer.Ognl.eval("!(a == 'y')", f))).isTrue();
        assertThat(MyBatisRenderer.Ognl.truth(MyBatisRenderer.Ognl.eval("@org.Utils@isNotEmpty(a)", f))).isTrue();
        assertThat(MyBatisRenderer.Ognl.truth(MyBatisRenderer.Ognl.eval("'Y'.equals(a)", f))).isFalse();
        assertThat(MyBatisRenderer.Ognl.truth(MyBatisRenderer.Ognl.eval("a ==", f))).isFalse(); // unreadable: false
    }

    @Test
    void relaxDropsUnresolvedTermsAtEveryLevelAndThePaging() throws Exception {
        Map<String, Object> p = new HashMap<>();
        p.put("srchYy", "2023");
        p.put("pageTy", "WT");
        MyBatisRenderer.Rendered r = MyBatisRenderer.render(template(), p); // no user: its terms go too
        String relaxed = SqlRelaxer.relax(r.sql(), r.unresolved());
        assertThat(relaxed).contains("NOT IN ('01', '02')").contains("TO_CHAR(A.UPD_DT, 'YYYY') = :").contains("T.STTUS = 'C3'")
                .doesNotContain("USER_ID =").doesNotContain("VIEWER_ID =").doesNotContain("A.KIND IN").doesNotContain("ORDER BY")
                .doesNotContain("OFFSET");
        assertThat(SqlRelaxer.countSql(relaxed)).startsWith("SELECT COUNT(*)");
    }

    @Test
    void inListFollowedByMoreConditionsIsReadAsTwoTerms() throws Exception {
        // JSqlParser 5.3 reads "a IN ('1') AND b = 2" as a IN (('1') AND b = 2)
        String relaxed = SqlRelaxer.relax("SELECT X FROM T WHERE S IN ('1', '2') AND K = :b1 AND Y = :b2", Set.of("b2"));
        assertThat(relaxed).contains("S IN ('1', '2')").contains("K = :b1").doesNotContain(":b2");
    }

    @Test
    void valuesOfAnEqualityTermAndTheColumnsTheUserIsComparedWith() throws Exception {
        Map<String, Object> p = new HashMap<>();
        p.put("suserId", "u1");
        p.put("srchYy", "__FIT__");
        MyBatisRenderer.Rendered r = MyBatisRenderer.render(template(), p);
        Set<String> year = r.bindsOf("srchYy");
        String sql = SqlRelaxer.valuesSql(r.sql(), r.unresolved(), year, 5);
        assertThat(sql).contains("TO_CHAR(A.UPD_DT, 'YYYY') AS FIT_V").contains("GROUP BY FIT_V").contains("USER_ID = :")
                .doesNotContain("= :" + year.iterator().next());

        List<SqlRelaxer.Anchor> a = SqlRelaxer.anchors(r.sql(), r.bindsOf("suserId"));
        assertThat(a).extracting(SqlRelaxer.Anchor::table).containsExactly("TB_SIGN_USER", "TB_SIGN_VIEWER");
        assertThat(a).extracting(SqlRelaxer.Anchor::column).containsExactly("USER_ID", "VIEWER_ID");
    }
}
