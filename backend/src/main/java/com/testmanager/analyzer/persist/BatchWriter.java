package com.testmanager.analyzer.persist;

import java.util.function.Consumer;

import org.apache.ibatis.session.ExecutorType;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.springframework.stereotype.Component;

import com.testmanager.analyzer.config.AnalyzerProperties;

/**
 * One stage = one transaction on a BATCH session (design 2.3, 7.4): statements are flushed every
 * {@code analyzer.batch.size} rows and committed at the end; any failure rolls the stage back.
 */
@Component
public class BatchWriter {

    private final SqlSessionFactory factory;
    private final int batchSize;

    public BatchWriter(SqlSessionFactory factory, AnalyzerProperties props) {
        this.factory = factory;
        this.batchSize = props.getBatch().getSize();
    }

    public final class Batch {
        private final SqlSession session;
        private final AnalysisFactMapper mapper;
        private FrontendFactMapper feMapper;
        private com.testmanager.analyzer.ai.persist.AiMapper aiMapper;
        private int pending;
        private long total;

        private Batch(SqlSession session) {
            this.session = session;
            this.mapper = session.getMapper(AnalysisFactMapper.class);
        }

        public void add(Consumer<AnalysisFactMapper> statement) {
            statement.accept(mapper);
            total++;
            if (++pending >= batchSize) {
                session.flushStatements();
                pending = 0;
            }
        }

        /** Frontend fact statements on the same BATCH session and transaction. */
        public void fe(Consumer<FrontendFactMapper> statement) {
            if (feMapper == null) {
                feMapper = session.getMapper(FrontendFactMapper.class);
            }
            statement.accept(feMapper);
            total++;
            if (++pending >= batchSize) {
                session.flushStatements();
                pending = 0;
            }
        }

        /** AI statements (design step2 13장) on the same BATCH session and transaction. */
        public void ai(Consumer<com.testmanager.analyzer.ai.persist.AiMapper> statement) {
            if (aiMapper == null) {
                aiMapper = session.getMapper(com.testmanager.analyzer.ai.persist.AiMapper.class);
            }
            statement.accept(aiMapper);
            total++;
            if (++pending >= batchSize) {
                session.flushStatements();
                pending = 0;
            }
        }

        public long total() {
            return total;
        }
    }

    public long inTransaction(Consumer<Batch> work) {
        try (SqlSession session = factory.openSession(ExecutorType.BATCH, false)) {
            Batch batch = new Batch(session);
            work.accept(batch);
            session.flushStatements();
            session.commit();
            return batch.total();
        } // close() without commit rolls back
    }
}
