package com.testmanager.analyzer.persist;

import java.util.function.LongSupplier;

/**
 * Fact IDs from SEQ_TM_ANALYZER_ID (INCREMENT BY 1000): one round trip hands out 1000 IDs,
 * so methods, calls and steps can reference each other before they are inserted.
 */
public class SequenceIdGenerator implements LongSupplier {

    private static final int BLOCK = 1000;
    private final AnalysisRunMapper mapper;
    private long next;
    private long end;

    public SequenceIdGenerator(AnalysisRunMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public synchronized long getAsLong() {
        if (next >= end) {
            next = mapper.nextIdBlock();
            end = next + BLOCK;
        }
        return next++;
    }
}
