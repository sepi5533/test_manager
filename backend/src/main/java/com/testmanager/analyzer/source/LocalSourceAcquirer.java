package com.testmanager.analyzer.source;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;

/** Analyzes a directory in place. Records the Git HEAD when the directory is a Git work tree. */
public class LocalSourceAcquirer implements SourceAcquirer {

    private final List<Path> allowedRoots;

    public LocalSourceAcquirer(List<String> allowedRoots) {
        this.allowedRoots = allowedRoots.stream().map(p -> Path.of(p).toAbsolutePath().normalize()).toList();
    }

    @Override
    public String vcsType() {
        return "LOCAL";
    }

    @Override
    public AcquiredSource acquire(SourceRequest request, Path workDir) throws IOException {
        if (request.sourcePath() == null || request.sourcePath().isBlank()) {
            throw new IllegalArgumentException("sourcePath is required for LOCAL");
        }
        Path root = Path.of(request.sourcePath()).toAbsolutePath().normalize();
        if (!Files.isDirectory(root)) {
            throw new IOException("source directory not found: " + root);
        }
        Path real = root.toRealPath();
        if (!allowedRoots.isEmpty() && allowedRoots.stream().noneMatch(real::startsWith)) {
            throw new IllegalArgumentException("sourcePath is outside analyzer.source.allowed-local-roots");
        }
        return new AcquiredSource(real, gitHead(real));
    }

    private static String gitHead(Path dir) {
        FileRepositoryBuilder builder = new FileRepositoryBuilder().readEnvironment().findGitDir(dir.toFile());
        if (builder.getGitDir() == null) {
            return null;
        }
        try (Repository repo = builder.build()) {
            ObjectId head = repo.resolve("HEAD");
            return head == null ? null : head.name();
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }
}
