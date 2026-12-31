package tmunit;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Stands in for the system on the other side of an interface: a mail or HTTP server on this computer, alive for one test.
 * The target's code talks to it through a real client, and what arrives is part of the test result. Nothing is passed on.
 *
 * <p>What it does is said by a map. MAIL: mode ACCEPT, REJECT_TO (550 for the address in rejectTo, or for every address),
 * REJECT_DATA (554 after the content), DOWN (nothing listens). HTTP: mode ANSWER (status, contentType, body), SILENT (no
 * answer for 15 seconds), DOWN.
 */
final class Outside implements AutoCloseable {

    private static final Pattern WORD = Pattern.compile("=\\?([^?]+)\\?([BbQq])\\?([^?]*)\\?=");
    private static final Pattern ADDRESS = Pattern.compile("<([^>]*)>");
    private static final int MAX_CHARS = 10_000_000;
    /** Client class → how to make one: "new", or a static method without arguments. */
    private static final Map<String, String> HTTP_CLIENTS = Map.of("org.springframework.web.client.RestTemplate", "new", "org.springframework.web.client.RestOperations",
            "org.springframework.web.client.RestTemplate", "org.springframework.web.client.RestClient", "create", "org.springframework.web.client.RestClient$Builder", "builder",
            "org.springframework.web.reactive.function.client.WebClient", "create", "org.springframework.web.reactive.function.client.WebClient$Builder", "builder",
            "org.springframework.boot.web.client.RestTemplateBuilder", "new", "org.springframework.boot.restclient.RestTemplateBuilder", "new", "java.net.http.HttpClient", "newHttpClient");

    private final String kind;
    private final Map<String, Object> how;
    private final List<Object> arrived = new ArrayList<>();
    private ServerSocket mail;
    private com.sun.net.httpserver.HttpServer http;
    final int port;

    Outside(Map<String, Object> how) throws IOException {
        this.how = how;
        this.kind = String.valueOf(how.get("kind"));
        String mode = mode();
        List<String> known = "MAIL".equals(kind) ? List.of("ACCEPT", "REJECT_TO", "REJECT_DATA", "DOWN") : "HTTP".equals(kind) ? List.of("ANSWER", "SILENT", "DOWN") : List.of();
        if (!known.contains(mode)) {
            throw new IllegalArgumentException("모의 서버 동작을 알 수 없음: " + kind + " " + mode);
        }
        if (mode.equals("DOWN")) {
            try (ServerSocket s = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
                port = s.getLocalPort(); // free again after this line: a connection is refused
            }
        } else if (kind.equals("MAIL")) {
            mail = new ServerSocket(0, 20, InetAddress.getByName("127.0.0.1"));
            port = mail.getLocalPort();
            daemon(this::accept);
        } else {
            http = com.sun.net.httpserver.HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 20);
            port = http.getAddress().getPort();
            http.setExecutor(java.util.concurrent.Executors.newCachedThreadPool(r -> {
                Thread t = new Thread(r, "tm-outside");
                t.setDaemon(true);
                return t;
            }));
            http.createContext("/", this::answer);
            http.start();
        }
    }

    private String mode() {
        return String.valueOf(how.get("mode"));
    }

    /** What reached the server, in order. */
    synchronized List<Object> arrived() {
        return new ArrayList<>(arrived);
    }

    private synchronized void add(Map<String, Object> m) {
        arrived.add(m);
    }

    @Override
    public void close() {
        try {
            if (mail != null) {
                mail.close();
            }
        } catch (IOException e) {
            // the process ends soon
        }
        if (http != null) {
            http.stop(0);
        }
    }

    private static void daemon(Runnable r) {
        Thread t = new Thread(r, "tm-outside");
        t.setDaemon(true);
        t.start();
    }

    // ------------------------------------------------------------ clients of the target that talk to this server

    /** A real client for a type the target's object needs; null: not a client. */
    Object client(Class<?> c) throws ReflectiveOperationException {
        String n = c.getName();
        if (kind.equals("MAIL") && n.startsWith("org.springframework.mail.") && n.matches(".*\\.(JavaMailSender|JavaMailSenderImpl|MailSender)")) {
            Class<?> impl = Class.forName("org.springframework.mail.javamail.JavaMailSenderImpl");
            Object o = impl.getDeclaredConstructor().newInstance();
            impl.getMethod("setHost", String.class).invoke(o, "127.0.0.1");
            impl.getMethod("setPort", int.class).invoke(o, port);
            Properties p = new Properties();
            for (String k : List.of("connectiontimeout", "timeout", "writetimeout")) {
                p.setProperty("mail.smtp." + k, "10000");
            }
            impl.getMethod("setJavaMailProperties", Properties.class).invoke(o, p);
            return o;
        }
        String make = kind.equals("HTTP") ? HTTP_CLIENTS.get(n) : null;
        if (make == null) {
            return null;
        }
        return make.equals("new") ? c.getDeclaredConstructor().newInstance() : make.contains(".") ? Class.forName(make).getDeclaredConstructor().newInstance()
                : c.isMemberClass() ? c.getDeclaringClass().getMethod(make).invoke(null) : c.getMethod(make).invoke(null);
    }

    /** Address of this server for a setting whose name says it holds one; null: another setting. */
    String address(String setting) {
        return kind.equals("HTTP") && setting.matches("(?is).*(url|uri|host|endpoint).*") ? "http://127.0.0.1:" + port : null;
    }

    /** The port changes with every run, so it is written as a word. */
    Object steady(Object o) {
        if (o instanceof String s) {
            return s.replace(String.valueOf(port), "(포트)");
        }
        if (o instanceof Map<?, ?> m) {
            Map<String, Object> out = new LinkedHashMap<>();
            m.forEach((k, v) -> out.put(String.valueOf(k), steady(v)));
            return out;
        }
        return o instanceof List<?> l ? new ArrayList<>(l.stream().map(x -> x == null ? null : steady(x)).toList()) : o;
    }

    // ------------------------------------------------------------ HTTP

    private void answer(com.sun.net.httpserver.HttpExchange x) throws IOException {
        try (x) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("result", mode().equals("SILENT") ? "응답 안 함" : "HTTP " + status());
            m.put("method", x.getRequestMethod());
            m.put("path", x.getRequestURI().getPath());
            m.put("query", x.getRequestURI().getQuery());
            m.put("contentType", x.getRequestHeaders().getFirst("Content-Type"));
            m.put("body", new String(x.getRequestBody().readNBytes(MAX_CHARS), StandardCharsets.UTF_8));
            add(m);
            if (mode().equals("SILENT")) {
                Thread.sleep(15_000);
                return;
            }
            byte[] b = String.valueOf(how.getOrDefault("body", "")).getBytes(StandardCharsets.UTF_8);
            x.getResponseHeaders().set("Content-Type", String.valueOf(how.getOrDefault("contentType", "application/json;charset=UTF-8")));
            x.sendResponseHeaders(status(), b.length == 0 ? -1 : b.length);
            if (b.length > 0) {
                x.getResponseBody().write(b);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private int status() {
        return new java.math.BigDecimal(String.valueOf(how.getOrDefault("status", 200))).intValue();
    }

    // ------------------------------------------------------------ SMTP

    private void accept() {
        while (!mail.isClosed()) {
            try {
                Socket c = mail.accept();
                daemon(() -> talk(c));
            } catch (IOException e) {
                return; // closed
            }
        }
    }

    private void talk(Socket socket) {
        try (socket) {
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.ISO_8859_1));
            OutputStream out = socket.getOutputStream();
            say(out, "220 test-manager");
            String from = "";
            List<Object> to = new ArrayList<>();
            String line;
            while ((line = in.readLine()) != null) {
                String up = line.toUpperCase(Locale.ROOT);
                if (up.startsWith("MAIL FROM:")) {
                    from = inBrackets(line);
                    to.clear();
                    say(out, "250 ok");
                } else if (up.startsWith("RCPT TO:")) {
                    String a = inBrackets(line);
                    Object no = how.get("rejectTo");
                    if (mode().equals("REJECT_TO") && (no == null || a.equalsIgnoreCase(no.toString()))) {
                        add(Unit.map("result", "수신자 거부", "toEmail", Unit.list(a)));
                        say(out, "550 5.1.1 mailbox unavailable");
                    } else {
                        to.add(a);
                        say(out, "250 ok");
                    }
                } else if (up.equals("DATA")) {
                    if (to.isEmpty()) {
                        say(out, "503 no recipient");
                        continue;
                    }
                    say(out, "354 end with .");
                    StringBuilder b = new StringBuilder();
                    while ((line = in.readLine()) != null && !line.equals(".") && b.length() < MAX_CHARS) {
                        b.append(line.startsWith(".") ? line.substring(1) : line).append('\n');
                    }
                    boolean no = mode().equals("REJECT_DATA");
                    Map<String, Object> m = Unit.map("result", no ? "내용 거부" : "받음", "fromEmail", from, "toEmail", new ArrayList<>(to));
                    message(b.toString(), m);
                    add(m); // before the answer: the client goes on after it
                    say(out, no ? "554 5.7.1 message refused" : "250 ok");
                } else if (up.startsWith("QUIT")) {
                    say(out, "221 bye");
                    return;
                } else {
                    say(out, up.startsWith("EHLO") ? "250-test-manager\r\n250 8BITMIME" : up.matches("(HELO|NOOP|RSET).*") ? "250 ok" : "502 not supported");
                }
            }
        } catch (IOException e) {
            // the client went away
        }
    }

    private static void say(OutputStream out, String s) throws IOException {
        out.write((s + "\r\n").getBytes(StandardCharsets.US_ASCII));
        out.flush();
    }

    private static String inBrackets(String line) {
        Matcher m = ADDRESS.matcher(line);
        return m.find() ? m.group(1) : line.substring(line.indexOf(':') + 1).strip();
    }

    /** Raw message (one char per byte) → names, subject, content. Date and message id differ every time and are left out. */
    static void message(String raw, Map<String, Object> m) {
        Map<String, String> h = headers(raw);
        m.put("fromUserName", name(h.get("from")));
        m.put("toUserName", name(h.get("to")));
        for (String k : List.of("cc", "bcc")) {
            if (h.containsKey(k)) {
                m.put(k + "Email", words(h.get(k)));
            }
        }
        m.put("subject", h.containsKey("subject") ? words(h.get("subject")) : null);
        List<Object> files = new ArrayList<>();
        part(raw, m, files, 0);
        m.put("attachments", files);
    }

    private static Map<String, String> headers(String part) {
        int end = part.startsWith("\n") ? 0 : part.indexOf("\n\n");
        Map<String, String> h = new LinkedHashMap<>();
        for (String l : (end < 0 ? part : part.substring(0, end)).replaceAll("\n[ \t]+", " ").split("\n")) {
            int c = l.indexOf(':');
            if (c > 0) {
                h.putIfAbsent(l.substring(0, c).strip().toLowerCase(Locale.ROOT), l.substring(c + 1).strip());
            }
        }
        return h;
    }

    private static void part(String raw, Map<String, Object> m, List<Object> files, int depth) {
        Map<String, String> h = headers(raw);
        int end = raw.startsWith("\n") ? 1 : raw.indexOf("\n\n") + 2;
        String body = end < 2 && !raw.startsWith("\n") ? "" : raw.substring(end);
        String type = h.getOrDefault("content-type", "text/plain");
        String boundary = option(type, "boundary");
        if (boundary != null && depth < 5) {
            String[] parts = ("\n" + body).split("\n--" + Pattern.quote(boundary));
            Arrays.stream(parts).skip(1).filter(p -> !p.startsWith("--")).forEach(p -> part(p.substring(p.indexOf('\n') + 1), m, files, depth + 1));
            return;
        }
        String file = option(h.getOrDefault("content-disposition", ""), "filename");
        if (file == null) {
            file = option(type, "name");
        }
        byte[] b = switch (h.getOrDefault("content-transfer-encoding", "").toLowerCase(Locale.ROOT)) {
            case "base64" -> Base64.getMimeDecoder().decode(body);
            case "quoted-printable" -> quoted(body.replace("=\n", ""), false);
            default -> body.getBytes(StandardCharsets.ISO_8859_1);
        };
        if (file != null) {
            files.add(Unit.map("name", words(file), "bytes", b.length));
        } else if (!m.containsKey("body")) {
            String cs = option(type, "charset");
            m.put("contentType", type.replaceAll(";.*", "").strip().toLowerCase(Locale.ROOT));
            m.put("body", new String(b, cs == null ? StandardCharsets.UTF_8 : Charset.forName(cs)).replace("\r\n", "\n").stripTrailing());
        }
    }

    private static String option(String header, String name) {
        Matcher m = Pattern.compile("(?i);\\s*" + name + "\\s*=\\s*(?:\"([^\"]*)\"|([^;\\s]+))").matcher(header);
        return m.find() ? m.group(1) != null ? m.group(1) : m.group(2) : null;
    }

    private static String name(String header) {
        return header == null || !header.contains("<") ? null : words(header.substring(0, header.indexOf('<')).strip().replaceAll("^\"|\"$", ""));
    }

    /** RFC 2047 encoded words; neighbours in one charset are joined first, for a letter may be cut between them. */
    static String words(String s) {
        Matcher m = WORD.matcher(s.replaceAll("\\?=\\s+=\\?", "?==?"));
        StringBuilder out = new StringBuilder();
        java.io.ByteArrayOutputStream held = new java.io.ByteArrayOutputStream();
        Charset cs = StandardCharsets.UTF_8;
        String t = s.replaceAll("\\?=\\s+=\\?", "?==?");
        int at = 0;
        while (m.find()) {
            Charset c = Charset.forName(m.group(1));
            if (m.start() > at || !c.equals(cs)) {
                out.append(held.toString(cs)).append(t, at, m.start());
                held.reset();
            }
            cs = c;
            held.writeBytes("B".equalsIgnoreCase(m.group(2)) ? Base64.getDecoder().decode(m.group(3)) : quoted(m.group(3), true));
            at = m.end();
        }
        return out.append(held.toString(cs)).append(at == 0 ? new String(t.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8) : t.substring(at)).toString();
    }

    private static byte[] quoted(String s, boolean word) {
        java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '=' && i + 2 < s.length() && s.substring(i + 1, i + 3).matches("[0-9A-Fa-f]{2}")) {
                b.write(Integer.parseInt(s.substring(i + 1, i + 3), 16));
                i += 2;
            } else {
                b.write(word && c == '_' ? ' ' : c);
            }
        }
        return b.toByteArray();
    }
}
