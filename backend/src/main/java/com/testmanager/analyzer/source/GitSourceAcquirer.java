package com.testmanager.analyzer.source;

import java.nio.file.Path;

import org.eclipse.jgit.api.CloneCommand;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;

/** Clones with JGit (no git binary needed) and checks out the requested commit. */
public class GitSourceAcquirer implements SourceAcquirer {

    private final String username;
    private final String password;

    public GitSourceAcquirer(String username, String password) {
        this.username = username;
        this.password = password;
    }

    @Override
    public String vcsType() {
        return "GIT";
    }

    @Override
    public AcquiredSource acquire(SourceRequest request, Path workDir) throws Exception {
        if (request.repoUrl() == null || request.repoUrl().isBlank()) {
            throw new IllegalArgumentException("repoUrl is required for GIT");
        }
        CloneCommand clone = Git.cloneRepository()
                .setURI(request.repoUrl())
                .setDirectory(workDir.toFile())
                .setCloneAllBranches(false);
        if (request.branch() != null && !request.branch().isBlank()) {
            clone.setBranch(request.branch());
        }
        if (username != null && !username.isBlank()) {
            clone.setCredentialsProvider(new UsernamePasswordCredentialsProvider(username, password == null ? "" : password));
        }
        try (Git git = clone.call()) {
            if (request.revision() != null && !request.revision().isBlank()) {
                git.checkout().setName(request.revision()).call();
            }
            ObjectId head = git.getRepository().resolve("HEAD");
            return new AcquiredSource(workDir, head == null ? null : head.name());
        }
    }
}
