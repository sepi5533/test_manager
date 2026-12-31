package com.testmanager.analyzer.exec.mail;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

class MockMailServerTest {

    @Test
    void keepsWhatWouldHaveBeenSentWithMaskedAddresses() throws IOException {
        MockMailServer s = new MockMailServer();
        int port = (int) s.start(0).get("port");
        try (Socket c = new Socket(InetAddress.getLoopbackAddress(), port)) {
            BufferedReader in = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.US_ASCII));
            assertThat(in.readLine()).startsWith("220");
            for (String line : List.of("HELO me", "MAIL FROM:<sender@example.com>", "RCPT TO:<gildong@example.com>", "DATA",
                    "Subject: =?UTF-8?B?7KCQ6rKA?=\r\n =?UTF-8?B?IOyViOuCtA==?=\r\n\r\nbody Subject: x\r\n.", "QUIT")) {
                c.getOutputStream().write((line + "\r\n").getBytes(StandardCharsets.US_ASCII));
                assertThat(in.readLine()).matches("(250|354|221).*");
            }
        }
        List<MockMailServer.Mail> mails = s.since(0);
        assertThat(mails).hasSize(1);
        assertThat(mails.get(0).subject()).isEqualTo("점검 안내");
        assertThat(mails.get(0).to()).containsExactly("g***@example.com");
        assertThat(s.since(1)).isEmpty();
        s.stop();
        assertThat(s.running()).isFalse();
    }
}
