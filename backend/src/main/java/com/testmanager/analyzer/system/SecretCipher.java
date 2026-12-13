package com.testmanager.analyzer.system;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.config.AnalyzerProperties;

/**
 * AES-GCM encryption of stored secrets (system_info_manager 5.6, Q3): TB_SYS_SECRET and TB_TEST_ENV_SECRET. Stored form
 * is "ENC1:" + Base64(12-byte IV + ciphertext + tag). The key is analyzer.security.secret-key (TM_SECRET_KEY, Base64 of
 * 16/24/32 bytes); without it a random key is created once in {workspaceDir}/keys/secret.key. Values without the prefix
 * are plain text written before encryption and are read as they are (and encrypted by SettingsBootstrap).
 */
@Component
public class SecretCipher {

    private static final Logger log = LoggerFactory.getLogger(SecretCipher.class);
    public static final String PREFIX = "ENC1:";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final AnalyzerProperties props;
    private final SecureRandom random = new SecureRandom();
    private volatile SecretKeySpec key;

    public SecretCipher(AnalyzerProperties props) {
        this.props = props;
    }

    /** For tests: a cipher with a fixed key. */
    public static SecretCipher withKey(byte[] raw) {
        SecretCipher c = new SecretCipher(new AnalyzerProperties());
        c.key = new SecretKeySpec(raw, "AES");
        return c;
    }

    public static boolean isEncrypted(String stored) {
        return stored != null && stored.startsWith(PREFIX);
    }

    public String encrypt(String plain) {
        if (plain == null) {
            return null;
        }
        try {
            byte[] iv = new byte[IV_BYTES];
            random.nextBytes(iv);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, key(), new GCMParameterSpec(TAG_BITS, iv));
            byte[] ct = c.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            byte[] all = new byte[iv.length + ct.length];
            System.arraycopy(iv, 0, all, 0, iv.length);
            System.arraycopy(ct, 0, all, iv.length, ct.length);
            return PREFIX + Base64.getEncoder().encodeToString(all);
        } catch (GeneralSecurityException e) {
            throw new AnalyzerException(ErrorCode.API_001, "비밀값 암호화 실패: " + e.getClass().getSimpleName(), e);
        }
    }

    /** Plain value of a stored secret; legacy plain text is returned as it is. */
    public String decrypt(String stored) {
        if (stored == null || !isEncrypted(stored)) {
            return stored;
        }
        try {
            byte[] all = Base64.getDecoder().decode(stored.substring(PREFIX.length()));
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(TAG_BITS, all, 0, IV_BYTES));
            return new String(c.doFinal(all, IV_BYTES, all.length - IV_BYTES), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new AnalyzerException(ErrorCode.API_001,
                    "비밀값을 복호화할 수 없습니다 (서버 키 TM_SECRET_KEY가 바뀌었으면 비밀값을 다시 저장하세요)", e);
        }
    }

    private SecretKeySpec key() {
        SecretKeySpec k = key;
        if (k == null) {
            synchronized (this) {
                k = key;
                if (k == null) {
                    key = k = new SecretKeySpec(loadKey(), "AES");
                }
            }
        }
        return k;
    }

    private byte[] loadKey() {
        String configured = props.getSecurity() == null ? null : props.getSecurity().getSecretKey();
        if (configured != null && !configured.isBlank()) {
            return checked(Base64.getDecoder().decode(configured.strip()), "analyzer.security.secret-key");
        }
        Path file = Path.of(props.getWorkspaceDir(), "keys", "secret.key");
        try {
            if (Files.isRegularFile(file)) {
                return checked(Base64.getDecoder().decode(Files.readString(file, StandardCharsets.US_ASCII).strip()), file.toString());
            }
            byte[] raw = new byte[32];
            random.nextBytes(raw);
            Files.createDirectories(file.getParent());
            Files.writeString(file, Base64.getEncoder().encodeToString(raw), StandardCharsets.US_ASCII, StandardOpenOption.CREATE_NEW);
            log.warn("TM_SECRET_KEY not set: created secret key file {} (back it up, or set TM_SECRET_KEY)", file);
            return raw;
        } catch (IOException e) {
            throw new AnalyzerException(ErrorCode.API_001, "비밀값 키 파일을 읽거나 만들 수 없습니다: " + file, e);
        }
    }

    private static byte[] checked(byte[] raw, String where) {
        if (raw.length != 16 && raw.length != 24 && raw.length != 32) {
            throw new AnalyzerException(ErrorCode.API_001, "비밀값 키는 Base64 16/24/32바이트여야 합니다: " + where);
        }
        return raw;
    }
}
