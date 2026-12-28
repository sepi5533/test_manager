package com.testmanager.analyzer.sql;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SqlExpansionTest {

    private static DynamicSqlExpander.Expansion expand(String mapperXml, String stmtId) throws Exception {
        XNode root = SecureXmlReader.parse(mapperXml);
        String ns = root.attr("namespace");
        Map<String, XNode> frags = new java.util.HashMap<>();
        root.elements().stream().filter(e -> e.name().equals("sql")).forEach(e -> frags.put(ns + "." + e.attr("id"), e));
        XNode stmt = root.elements().stream().filter(e -> stmtId.equals(e.attr("id")) && !e.name().equals("sql"))
                .findFirst().orElseThrow();
        return new DynamicSqlExpander(frags, 10).expand(stmt, ns);
    }

    @Test
    void trimAndNestedIncludes() throws Exception {
        String xml = """
                <mapper namespace="a.B">
                  <sql id="cols">ID, NAME</sql>
                  <sql id="all"><include refid="cols"/>, AGE</sql>
                  <select id="s">SELECT <include refid="all"/> FROM T
                    <trim prefix="WHERE" prefixOverrides="AND |OR ">
                      <if test="a">AND A = #{a}</if>
                      <if test="b">OR B = #{b}</if>
                    </trim>
                  </select>
                </mapper>""";
        DynamicSqlExpander.Expansion x = expand(xml, "s");
        assertThat(x.sql()).isEqualTo("SELECT ID, NAME, AGE FROM T\nWHERE A = #{a}\nOR B = #{b}");
        assertThat(x.dynamic()).isTrue();
        assertThat(x.includeErrors()).isEmpty();
    }

    @Test
    void branchesDoNotGrowTogether() throws Exception {
        String xml = """
                <mapper namespace="a.B">
                  <sql id="src">SELECT A FROM <choose><when test="b">TB_A</when><otherwise>TB_B</otherwise></choose></sql>
                  <select id="s"><include refid="src"/> WHERE (<if test="c">C = #{c}</if>) AND X=#{x}<if test="d">AND D &lt; 1</if><if test="o">ORDER BY A <choose><when test="p">DESC</when><otherwise>ASC</otherwise></choose>, B</if></select>
                </mapper>""";
        assertThat(expand(xml, "s").sql())
                .isEqualTo("SELECT A FROM TB_A TB_B WHERE (C = #{c}) AND X=#{x} AND D < 1 ORDER BY A DESC ASC, B");
    }

    @Test
    void includeCycleAndMissingAreReported() throws Exception {
        String xml = """
                <mapper namespace="a.B">
                  <sql id="x">X <include refid="y"/></sql>
                  <sql id="y">Y <include refid="x"/></sql>
                  <select id="s">SELECT <include refid="x"/> <include refid="nope"/></select>
                </mapper>""";
        DynamicSqlExpander.Expansion x = expand(xml, "s");
        assertThat(x.includeErrors()).hasSize(2);
        assertThat(x.includeErrors().get(0)).startsWith("include cycle: a.B.x -> a.B.y -> a.B.x");
        assertThat(x.includeErrors().get(1)).startsWith("include not found: a.B.nope");
    }

    @Test
    void externalEntitiesAreNeverLoaded(@TempDir Path dir) throws Exception {
        Path secret = Files.writeString(dir.resolve("secret.txt"), "TOP-SECRET");
        String xml = "<?xml version=\"1.0\"?>\n"
                + "<!DOCTYPE mapper [<!ENTITY xxe SYSTEM \"" + secret.toUri() + "\">]>\n"
                + "<mapper namespace=\"a.B\"><select id=\"s\">SELECT '&xxe;' FROM DUAL</select></mapper>";
        DynamicSqlExpander.Expansion x = expand(xml, "s");
        assertThat(x.sql()).doesNotContain("TOP-SECRET");
    }

    @Test
    void mybatisDoctypeDoesNotNeedNetwork() throws Exception {
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://unreachable.invalid/mybatis-3-mapper.dtd">
                <mapper namespace="a.B"><select id="s">SELECT 1 FROM DUAL</select></mapper>""";
        assertThat(expand(xml, "s").sql()).isEqualTo("SELECT 1 FROM DUAL");
    }

    @Test
    void normalizer() {
        assertThat(SqlNormalizer.normalize("select /*+ INDEX(t) */ a -- c\n from t where x = #{x} and y = 'ab  c'"))
                .isEqualTo("SELECT /*+ INDEX(t) */ A FROM T WHERE X = ? AND Y = 'ab  c'");
    }
}
