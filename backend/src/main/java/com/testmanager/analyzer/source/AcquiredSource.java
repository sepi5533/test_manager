package com.testmanager.analyzer.source;

import java.nio.file.Path;

/** Prepared source tree and the commit/revision it represents (null when unknown). */
public record AcquiredSource(Path root, String commitId) {
}
