package com.testmanager.analyzer.exec.mail;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.testmanager.analyzer.exec.engine.Masker;

import jakarta.annotation.PreDestroy;

/**
 * SMTP server that accepts every mail and sends none (모의 메일 서버). A server under test points its mail host at it, so
 * a batch can be checked for what it would have sent. Listens on this computer only; keeps the newest mails in memory with
 * the recipients masked.
 */
@Component
public class MockMailServer {

    private static final Logger log = LoggerFactory.getLogger(MockMailServer.class);
    private static final int KEEP = 200;
    private static final int MAX_BYTES = 5_000_000;
    private static final Pattern ADDRESS = Pattern.compile("<([^>]*)>");
    private static final Pattern WORD = Pattern.compile("=\\?([^?]+)\\?([BbQq])\\?([^?]*)\\?=");

    /** One received mail. */
    public record Mail(long no, String receivedAt, String from, List<String> to, String subject, int size) {
    }

    private final Deque<Mail> mails = new ArrayDeque<>();
    private ServerSocket server;
    private long received;

    public synchronized Map<String, Object> start(int port) throws IOException {
        if (server == null || server.isClosed()) {
            ServerSocket s = new ServerSocket(port, 20, InetAddress.getLoopbackAddress());
            server = s;
            daemon(() -> accept(s), "mock-mail");
            log.info("mock mail server listens on 127.0.0.1:{}", s.getLocalPort());
        }
        return status();
    }

    @PreDestroy
    public synchronized void stop() {
        if (server != null) {
            try {
                server.close();
            } catch (IOException e) {
                log.debug("mock mail close: {}", e.toString());
            }
            server = null;
        }
    }

    public synchronized boolean running() {
        return server != null && !server.isClosed();
    }

    /** Number of mails received since the start of this application. */
    public synchronized long received() {
        return received;
    }

    /** Mails received after the first {@code mark} ones, oldest first. */
    public synchronized List<Mail> since(long mark) {
        return mails.stream().filter(m -> m.no() > mark).toList();
    }

    public synchronized void clear() {
        mails.clear();
    }

    public synchronized Map<String, Object> status() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("running", running());
        m.put("port", running() ? server.getLocalPort() : null);
        List<Mail> newest = new ArrayList<>(mails);
        java.util.Collections.reverse(newest);
        m.put("mails", newest);
        return m;
    }

    private static void daemon(Runnable r, String name) {
        Thread t = new Thread(r, name);
        t.setDaemon(true);
        t.start();
    }

    private void accept(ServerSocket s) {
        while (!s.isClosed()) {
            try {
                Socket c = s.accept();
                daemon(() -> talk(c), "mock-mail-client");
            } catch (IOException e) {
                return; // closed
            }
        }
    }

    private void talk(Socket socket) {
        try (socket) {
            socket.setSoTimeout(60_000);
            // one char per byte: the size limit and the header bytes stay exact
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.ISO_8859_1));
            OutputStream out = socket.getOutputStream();
            say(out, "220 test-manager mock mail");
            String from = null;
            List<String> to = new ArrayList<>();
            String line;
            while ((line = in.readLine()) != null) {
                String up = line.toUpperCase(Locale.ROOT);
                if (up.startsWith("EHLO")) {
                    say(out, "250-test-manager\r\n250-8BITMIME\r\n250 AUTH PLAIN LOGIN");
                } else if (up.startsWith("AUTH LOGIN")) {
                    // the account is read and thrown away
                    if (line.strip().length() <= "AUTH LOGIN".length()) {
                        say(out, "334 VXNlcm5hbWU6");
                        in.readLine();
                    }
                    say(out, "334 UGFzc3dvcmQ6");
                    in.readLine();
                    say(out, "235 ok");
                } else if (up.startsWith("AUTH PLAIN")) {
                    if (line.strip().length() <= "AUTH PLAIN".length()) {
                        say(out, "334 ");
                        in.readLine();
                    }
                    say(out, "235 ok");
                } else if (up.startsWith("MAIL FROM:")) {
                    from = address(line);
                    to.clear();
                    say(out, "250 ok");
                } else if (up.startsWith("RCPT TO:")) {
                    to.add(address(line));
                    say(out, "250 ok");
                } else if (up.equals("DATA")) {
                    say(out, "354 end with .");
                    if (!data(in, from, to)) {
                        say(out, "552 too large");
                        return;
                    }
                    say(out, "250 ok");
                } else if (up.startsWith("RSET")) {
                    from = null;
                    to.clear();
                    say(out, "250 ok");
                } else if (up.startsWith("QUIT")) {
                    say(out, "221 bye");
                    return;
                } else {
                    say(out, up.startsWith("HELO") || up.startsWith("NOOP") ? "250 ok" : "502 not supported");
                }
            }
        } catch (IOException e) {
            log.debug("mock mail client: {}", e.toString());
        }
    }

    private boolean data(BufferedReader in, String from, List<String> to) throws IOException {
        StringBuilder subject = new StringBuilder();
        boolean header = true;
        boolean inSubject = false;
        int size = 0;
        String line;
        while ((line = in.readLine()) != null && !line.equals(".")) {
            size += line.length() + 2;
            if (size > MAX_BYTES) {
                return false;
            }
            if (header) {
                if (line.isEmpty()) {
                    header = false;
                } else if (inSubject && (line.startsWith(" ") || line.startsWith("\t"))) {
                    subject.append(line);
                } else {
                    inSubject = line.regionMatches(true, 0, "Subject:", 0, 8);
                    if (inSubject) {
                        subject.append(line.substring(8).strip());
                    }
                }
            }
        }
        if (line == null) {
            return true; // the client left before the end: not a mail
        }
        synchronized (this) {
            mails.addLast(new Mail(++received, LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString(), mask(from),
                    to.stream().map(MockMailServer::mask).toList(), Masker.text(decode(subject.toString())), size));
            while (mails.size() > KEEP) {
                mails.removeFirst();
            }
        }
        return true;
    }

    private static void say(OutputStream out, String s) throws IOException {
        out.write((s + "\r\n").getBytes(StandardCharsets.US_ASCII));
        out.flush();
    }

    private static String address(String line) {
        Matcher m = ADDRESS.matcher(line);
        return m.find() ? m.group(1) : line.substring(line.indexOf(':') + 1).strip();
    }

    /** a***@example.com */
    static String mask(String a) {
        int at = a == null ? -1 : a.indexOf('@');
        return at < 1 ? a == null || a.isEmpty() ? "" : Masker.MASK : a.charAt(0) + "***" + a.substring(at);
    }

    /** RFC 2047 encoded words (=?UTF-8?B?...?=); a raw header is read as UTF-8. */
    static String decode(String s) {
        Matcher m = WORD.matcher(s.replaceAll("\\?=\\s+=\\?", "?==?"));
        if (!m.find()) {
            return new String(s.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8);
        }
        StringBuilder sb = new StringBuilder();
        m.reset();
        while (m.find()) {
            String t;
            try {
                byte[] b = "B".equalsIgnoreCase(m.group(2)) ? Base64.getDecoder().decode(m.group(3)) : quoted(m.group(3));
                t = new String(b, Charset.forName(m.group(1)));
            } catch (IllegalArgumentException e) {
                t = m.group();
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(t));
        }
        return m.appendTail(sb).toString();
    }

    private static byte[] quoted(String s) {
        java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '=' && i + 2 < s.length()) {
                b.write(Integer.parseInt(s.substring(i + 1, i + 3), 16));
                i += 2;
            } else {
                b.write(c == '_' ? ' ' : c);
            }
        }
        return b.toByteArray();
    }
}
