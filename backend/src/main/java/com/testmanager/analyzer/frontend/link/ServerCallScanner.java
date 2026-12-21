package com.testmanager.analyzer.frontend.link;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Calls of endpoints from the server side, which the screen sources never show: URLs in Spring configuration XML
 * (Spring Security {@code defaultTargetUrl="/loginSuccess.do"}, {@code login-page}, a property {@code ...Url}) and
 * redirects or forwards in Java ({@code response.sendRedirect(ctx + "/loginSuccess.do")}, {@code "redirect:/a.do"}).
 * An endpoint no screen mentions but the server calls this way is SERVER_ONLY instead of UNLINKED.
 */
public final class ServerCallScanner {

    /** A server-side reference to a URL: where it is and what it is (trigger text). */
    public record ServerRef(String url, String file, int line, String trigger, Long fromMethodId) {
    }

    /** A controller or handler method of the backend RUN (TB_SRC_METHOD). */
    public record Method(long methodId, String className, String methodName, String snippet) {
    }

    private static final Set<String> SKIP_DIRS = Set.of("node_modules", ".git", ".svn", "target", "build", "dist", "classes");
    private static final long MAX_FILE = 1024L * 1024;
    private static final int MAX_FILES = 3000;
    private static final Pattern XML_COMMENT = Pattern.compile("<!--.*?-->", Pattern.DOTALL);
    /** loginUrl="/login.do", default-target-url="/main.do", login-page="/login.do" */
    private static final Pattern URL_ATTR = Pattern.compile("(?<![\\w:.-])([A-Za-z][\\w:.-]*)\\s*=\\s*\"(/[^\"\\s]*)\"");
    /** <property name="defaultTargetUrl" value="/a.do"/> or <property name="x"><value>/a.do</value> */
    private static final Pattern URL_PROPERTY = Pattern.compile(
            "<property\\s+name\\s*=\\s*\"([^\"]+)\"\\s*(?:value\\s*=\\s*\"(/[^\"\\s]*)\"|>\\s*<value>\\s*(/[^<\\s]*)\\s*</value>)");
    private static final Pattern URL_NAME = Pattern.compile("(?i).*(url|uri|target|page)");
    private static final Pattern STRING = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern JAVA_COMMENT = Pattern.compile("//[^\\n]*|/\\*.*?\\*/", Pattern.DOTALL);

    private ServerCallScanner() {
    }

    // ------------------------------------------------------------ configuration XML

    /** URLs in the XML files under the roots (duplicates of a root inside another are read once). */
    public static List<ServerRef> configRefs(List<Path> roots) {
        List<ServerRef> out = new ArrayList<>();
        Set<Path> seen = new java.util.HashSet<>();
        for (Path root : roots) {
            if (root == null || !Files.isDirectory(root)) {
                continue;
            }
            List<Path> files;
            try (Stream<Path> walk = Files.walk(root)) {
                files = walk.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".xml")
                        && !skipped(root, p)).limit(MAX_FILES).toList();
            } catch (IOException | RuntimeException e) {
                continue;
            }
            for (Path f : files) {
                if (!seen.add(f.toAbsolutePath().normalize())) {
                    continue;
                }
                String text = read(f);
                if (text != null) {
                    out.addAll(configRefs(root.relativize(f).toString().replace('\\', '/'), text));
                }
            }
        }
        return out;
    }

    /** URLs in one XML text: attributes named ...Url / ...Uri / ...Target / ...Page and such properties. */
    static List<ServerRef> configRefs(String file, String xml) {
        List<ServerRef> out = new ArrayList<>();
        if (xml.indexOf('/') < 0) {
            return out;
        }
        String s = blankComments(xml);
        Matcher a = URL_ATTR.matcher(s);
        while (a.find()) {
            String name = a.group(1);
            String local = name.substring(name.lastIndexOf(':') + 1);
            if (URL_NAME.matcher(local).matches()) {
                out.add(new ServerRef(a.group(2), file, line(s, a.start()), file(file) + " " + name, null));
            }
        }
        Matcher p = URL_PROPERTY.matcher(s);
        while (p.find()) {
            if (URL_NAME.matcher(p.group(1)).matches()) {
                String url = p.group(2) != null ? p.group(2) : p.group(3);
                out.add(new ServerRef(url, file, line(s, p.start()), file(file) + " " + p.group(1), null));
            }
        }
        return out;
    }

    // ------------------------------------------------------------ Java redirects and forwards

    private static final Pattern URL_CONSTANT = Pattern.compile(
            "\\bstatic\\s+final\\s+String\\s+([A-Za-z_]\\w*)\\s*=\\s*\"(/[^\"\\s]*)\"\\s*;|\\bfinal\\s+static\\s+String\\s+([A-Za-z_]\\w*)\\s*=\\s*\"(/[^\"\\s]*)\"\\s*;");
    private static final Pattern CLASS_NAME = Pattern.compile("\\b(?:class|interface|enum)\\s+([A-Za-z_]\\w*)");
    private static final Pattern CONSTANT_USE = Pattern.compile("\\b(?:([A-Z][\\w]*)\\.)?([A-Z][A-Z0-9_]*)\\b");

    /**
     * String constants holding a URL path in the Java sources under the roots ({@code static final String
     * MAIN_REDIRECT = "/goMain.do";}): by "Class.NAME", and by NAME when only one class defines it.
     */
    public static java.util.Map<String, String> urlConstants(List<Path> roots) {
        java.util.Map<String, String> out = new java.util.HashMap<>();
        java.util.Map<String, java.util.Set<String>> bare = new java.util.HashMap<>();
        for (Path root : roots) {
            if (root == null || !Files.isDirectory(root)) {
                continue;
            }
            List<Path> files;
            try (Stream<Path> walk = Files.walk(root)) {
                files = walk.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().endsWith(".java") && !skipped(root, p))
                        .limit(20000).toList();
            } catch (IOException | RuntimeException e) {
                continue;
            }
            for (Path f : files) {
                String text = read(f);
                if (text == null || !text.contains("static") || !text.contains("\"/")) {
                    continue;
                }
                Matcher cn = CLASS_NAME.matcher(text);
                String cls = cn.find() ? cn.group(1) : f.getFileName().toString().replace(".java", "");
                Matcher m = URL_CONSTANT.matcher(text);
                while (m.find()) {
                    String name = m.group(1) != null ? m.group(1) : m.group(3);
                    String value = m.group(1) != null ? m.group(2) : m.group(4);
                    out.put(cls + "." + name, value);
                    bare.computeIfAbsent(name, k -> new java.util.HashSet<>()).add(value);
                }
            }
        }
        bare.forEach((n, vs) -> {
            if (vs.size() == 1) {
                out.putIfAbsent(n, vs.iterator().next());
            }
        });
        return out;
    }

    /** URLs a method redirects or forwards to (string literals only). */
    public static List<ServerRef> javaRefs(List<Method> methods) {
        return javaRefs(methods, java.util.Map.of());
    }

    /**
     * URLs a method redirects or forwards to: statements with sendRedirect, RedirectView, getRedirectView,
     * getRequestDispatcher, "redirect:" or "forward:"; a URL constant ({@link #urlConstants}) in such a call counts too.
     */
    public static List<ServerRef> javaRefs(List<Method> methods, java.util.Map<String, String> constants) {
        List<ServerRef> out = new ArrayList<>();
        for (Method m : methods) {
            if (m.snippet() == null) {
                continue;
            }
            String code = JAVA_COMMENT.matcher(m.snippet()).replaceAll(" ");
            String cls = m.className() == null ? "" : m.className().substring(m.className().lastIndexOf('.') + 1);
            for (String stmt : code.split(";")) {
                boolean call = stmt.contains("sendRedirect") || stmt.contains("RedirectView") || stmt.contains("getRequestDispatcher");
                if (call && !constants.isEmpty()) {
                    Matcher cu = CONSTANT_USE.matcher(STRING.matcher(stmt).replaceAll("\"\""));
                    while (cu.find()) {
                        String v = cu.group(1) != null ? constants.get(cu.group(1) + "." + cu.group(2)) : null;
                        if (v == null) {
                            v = constants.get(cu.group(2));
                        }
                        if (v != null) {
                            int q = v.indexOf('?');
                            String how = stmt.contains("getRequestDispatcher") ? "포워드" : "리다이렉트";
                            out.add(new ServerRef(q >= 0 ? v.substring(0, q) : v, m.className(), 0,
                                    cls + "." + m.methodName() + " " + how + " (" + (cu.group(1) == null ? "" : cu.group(1) + ".") + cu.group(2) + ")",
                                    m.methodId()));
                        }
                    }
                }
                if (!call && !stmt.contains("redirect:") && !stmt.contains("forward:")) {
                    continue;
                }
                Matcher lit = STRING.matcher(stmt);
                while (lit.find()) {
                    String v = lit.group(1);
                    String how = v.startsWith("forward:") || stmt.contains("getRequestDispatcher") ? "포워드" : "리다이렉트";
                    boolean prefixed = v.startsWith("redirect:") || v.startsWith("forward:");
                    if (prefixed) {
                        v = v.substring(v.indexOf(':') + 1);
                    } else if (!call) {
                        continue; // a "redirect:" statement: only the prefixed literal is the target
                    }
                    int q = v.indexOf('?');
                    if (q >= 0) {
                        v = v.substring(0, q);
                    }
                    if (v.startsWith("/") && v.length() > 1) {
                        out.add(new ServerRef(v, m.className(), 0, cls + "." + m.methodName() + " " + how, m.methodId()));
                    }
                }
            }
        }
        return out;
    }

    // ------------------------------------------------------------ helpers

    private static String blankComments(String s) {
        Matcher m = XML_COMMENT.matcher(s);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            // keep the line count so line numbers stay right
            m.appendReplacement(sb, Matcher.quoteReplacement(m.group().replaceAll("[^\\n]", " ")));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private static int line(String s, int pos) {
        int n = 1;
        for (int i = 0; i < pos && i < s.length(); i++) {
            if (s.charAt(i) == '\n') {
                n++;
            }
        }
        return n;
    }

    private static String file(String path) {
        return path.substring(path.lastIndexOf('/') + 1);
    }

    private static boolean skipped(Path root, Path p) {
        for (Path part : root.relativize(p)) {
            if (SKIP_DIRS.contains(part.toString())) {
                return true;
            }
        }
        return false;
    }

    private static String read(Path p) {
        try {
            if (Files.size(p) > MAX_FILE) {
                return null;
            }
            byte[] b = Files.readAllBytes(p);
            String s = new String(b, StandardCharsets.UTF_8);
            return s.indexOf('\uFFFD') >= 0 ? new String(b, Charset.forName("MS949")) : s;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }
}
