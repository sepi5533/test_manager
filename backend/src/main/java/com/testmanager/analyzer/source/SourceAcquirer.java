package com.testmanager.analyzer.source;

import java.nio.file.Path;

public interface SourceAcquirer {

    String vcsType();

    /**
     * @param workDir empty directory reserved for this RUN (clone/checkout target)
     */
    AcquiredSource acquire(SourceRequest request, Path workDir) throws Exception;
}
