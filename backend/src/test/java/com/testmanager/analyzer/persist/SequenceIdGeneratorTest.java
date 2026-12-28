package com.testmanager.analyzer.persist;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.InputStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Types;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import javax.sql.DataSource;

import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.junit.jupiter.api.Test;

/**
 * More than one ID block within one MyBatis session (= one transaction): the session cache must not answer the second
 * NEXTVAL query, or 1,001 changes of a RUN get duplicate IDs (ORA-00001 on PK_CHG_ITEM / PK_IMPACT_ITEM).
 */
class SequenceIdGeneratorTest {

    private static final String XML = "mapper/analyzer/AnalysisRunMapper.xml";

    @Test
    void idsStayUniqueAcrossBlocksInOneSession() throws Exception {
        AtomicLong sequence = new AtomicLong(0);
        try (SqlSession session = open(sequence, 1000)) {
            SequenceIdGenerator ids = new SequenceIdGenerator(session.getMapper(AnalysisRunMapper.class));
            Set<Long> seen = new HashSet<>();
            for (int i = 0; i < 2500; i++) {
                seen.add(ids.getAsLong());
            }
            assertThat(seen).hasSize(2500);
            assertThat(sequence.get()).isEqualTo(3000);
        }
    }

    @Test
    void runIdsAreNotCachedEither() throws Exception {
        try (SqlSession session = open(new AtomicLong(0), 1)) {
            AnalysisRunMapper mapper = session.getMapper(AnalysisRunMapper.class);
            assertThat(mapper.nextRunId()).isNotEqualTo(mapper.nextRunId());
        }
    }

    /** The real mapper XML on a JDBC stub whose every query returns the next value of the sequence. */
    private static SqlSession open(AtomicLong sequence, long step) throws Exception {
        DataSource ds = stub(DataSource.class, (p, m, a) -> "getConnection".equals(m.getName()) ? connection(sequence, step) : null);
        Configuration cfg = new Configuration(new Environment("test", new JdbcTransactionFactory(), ds));
        try (InputStream in = Resources.getResourceAsStream(XML)) {
            new XMLMapperBuilder(in, cfg, XML, cfg.getSqlFragments()).parse();
        }
        return new SqlSessionFactoryBuilder().build(cfg).openSession(true);
    }

    private static Connection connection(AtomicLong sequence, long step) {
        return stub(Connection.class, (p, m, a) -> switch (m.getName()) {
            case "prepareStatement" -> statement(sequence, step);
            case "getAutoCommit" -> true;
            default -> null;
        });
    }

    private static PreparedStatement statement(AtomicLong sequence, long step) {
        return stub(PreparedStatement.class, (p, m, a) -> switch (m.getName()) {
            case "execute" -> true;
            case "getResultSet" -> resultSet(sequence.addAndGet(step));
            case "getUpdateCount" -> -1;
            case "getMoreResults" -> false;
            default -> null;
        });
    }

    private static ResultSet resultSet(long value) {
        int[] row = {0};
        ResultSetMetaData meta = stub(ResultSetMetaData.class, (p, m, a) -> switch (m.getName()) {
            case "getColumnCount" -> 1;
            case "getColumnLabel", "getColumnName" -> "NEXTVAL";
            case "getColumnType" -> Types.NUMERIC;
            case "getColumnClassName" -> "java.lang.Long";
            default -> null;
        });
        return stub(ResultSet.class, (p, m, a) -> switch (m.getName()) {
            case "next" -> row[0]++ == 0;
            case "getMetaData" -> meta;
            case "getLong" -> value;
            case "getType" -> ResultSet.TYPE_FORWARD_ONLY;
            default -> null;
        });
    }

    @SuppressWarnings("unchecked")
    private static <T> T stub(Class<T> type, InvocationHandler h) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, (p, m, a) -> {
            Object v = h.invoke(p, m, a);
            if (v != null || !m.getReturnType().isPrimitive() || m.getReturnType() == void.class) {
                return v;
            }
            return m.getReturnType() == boolean.class ? (Object) false : (Object) 0;
        });
    }
}
