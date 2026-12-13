package com.testmanager.analyzer.source;

/** What to analyze: LOCAL sourcePath, or GIT/SVN repoUrl (+ branch, revision/commit). */
public record SourceRequest(String vcsType, String repoUrl, String sourcePath, String branch, String revision) {
}
