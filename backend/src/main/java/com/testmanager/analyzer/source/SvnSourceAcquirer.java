package com.testmanager.analyzer.source;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Checks out with the installed svn CLI (design 10.2). The password is passed on stdin
 * (--password-from-stdin, svn 1.10+) so it never shows in the process list.
 */
public class SvnSourceAcquirer implements SourceAcquirer {

    private final String svnCommand;
    private final String username;
    private final String password;
    private final int timeoutMinutes;

    public SvnSourceAcquirer(String svnCommand, String username, String password, int timeoutMinutes) {
        this.svnCommand = svnCommand;
        this.username = username;
        this.password = password;
        this.timeoutMinutes = timeoutMinutes;
    }

    @Override
    public String vcsType() {
        return "SVN";
    }

    @Override
    public AcquiredSource acquire(SourceRequest request, Path workDir) throws Exception {
        if (request.repoUrl() == null || request.repoUrl().isBlank()) {
            throw new IllegalArgumentException("repoUrl is required for SVN");
        }
        String url = request.repoUrl();
        if (request.revision() != null && !request.revision().isBlank()) {
            url = url + "@" + request.revision();
        }
        List<String> cmd = new ArrayList<>(List.of(svnCommand, "checkout", "--non-interactive", "--quiet"));
        addAuth(cmd);
        cmd.add(url);
        cmd.add(workDir.toString());
        run(cmd);

        List<String> info = new ArrayList<>(List.of(svnCommand, "info", "--non-interactive", "--show-item", "last-changed-revision"));
        info.add(workDir.toString());
        String rev = run(info).trim();
        return new AcquiredSource(workDir, rev.isEmpty() ? null : rev);
    }

    private void addAuth(List<String> cmd) {
        if (username != null && !username.isBlank()) {
            cmd.addAll(List.of("--username", username, "--password-from-stdin", "--no-auth-cache"));
        }
    }

    private String run(List<String> cmd) throws IOException, InterruptedException {
        Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
        try (OutputStream in = p.getOutputStream()) {
            if (cmd.contains("--password-from-stdin") && password != null) {
                in.write((password + "\n").getBytes(StandardCharsets.UTF_8));
            }
        }
        // svn output is small (--quiet / --show-item); read it fully then wait.
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        if (!p.waitFor(timeoutMinutes, TimeUnit.MINUTES)) {
            p.destroyForcibly();
            throw new IOException("svn timed out after " + timeoutMinutes + " minutes");
        }
        if (p.exitValue() != 0) {
            throw new IOException("svn " + cmd.get(1) + " failed (exit " + p.exitValue() + "): "
                    + out.lines().limit(5).reduce("", (a, b) -> a + " " + b).trim());
        }
        return out;
    }
}
