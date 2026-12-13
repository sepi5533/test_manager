package com.testmanager.analyzer.system;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * System secrets (system_info_manager 5.6 TB_SYS_SECRET): the VCS account of a system's repositories. Values are stored
 * AES-GCM encrypted and never returned by the API; the screen only learns whether a kind is stored. A source unit RUN
 * uses the system values first, then the global .env values (GIT_* / SVN_*).
 */
@Service
public class SystemSecretService {

    /** Password of the DB_QUERY menu source's own account (set on the menu source tab, not the credentials table). */
    public static final String MENU_DB_PASSWORD = "MENU_DB_PASSWORD";

    /** Kinds, with the label shown on the screen. USERNAME kinds are not secret but belong to the same account. */
    public static final Map<String, String> KINDS = new LinkedHashMap<>();

    static {
        KINDS.put("GIT_USERNAME", "Git 사용자");
        KINDS.put("GIT_PASSWORD", "Git 비밀번호");
        KINDS.put("GIT_TOKEN", "Git 토큰");
        KINDS.put("SVN_USERNAME", "SVN 사용자");
        KINDS.put("SVN_PASSWORD", "SVN 비밀번호");
        KINDS.put(MENU_DB_PASSWORD, "메뉴 DB 비밀번호");
    }

    public record Account(String username, String password) {
    }

    private final NamedParameterJdbcTemplate jdbc;
    private final SecretCipher cipher;

    public SystemSecretService(DataSource dataSource, SecretCipher cipher) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.cipher = cipher;
    }

    /** Which kinds are stored (values are never returned). */
    public List<Map<String, Object>> status(String code) {
        SysValues.requireCode(code);
        Map<String, Map<String, Object>> stored = new LinkedHashMap<>();
        jdbc.query("SELECT SECRET_KIND, UPDATED_BY, UPDATED_AT FROM TB_SYS_SECRET WHERE SYSTEM_CODE = :c", new MapSqlParameterSource("c", code),
                rs -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("updatedBy", rs.getString(2));
                    m.put("updatedAt", rs.getTimestamp(3) == null ? null : rs.getTimestamp(3).toLocalDateTime().withNano(0).toString());
                    stored.put(rs.getString(1), m);
                });
        return KINDS.entrySet().stream().map(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("kind", e.getKey());
            m.put("label", e.getValue());
            m.put("stored", stored.containsKey(e.getKey()));
            if (stored.containsKey(e.getKey())) {
                m.putAll(stored.get(e.getKey()));
            }
            return m;
        }).toList();
    }

    /** Stores (value given) or removes (value empty / null) a secret. */
    public Map<String, Object> put(String code, String kind, String value, String user) {
        SysValues.requireCode(code);
        String u = SysValues.requireUser(user);
        if (!KINDS.containsKey(kind)) {
            throw SysValues.bad("비밀값 종류는 " + String.join(", ", KINDS.keySet()) + " 중 하나입니다");
        }
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM TB_SYS_SYSTEM WHERE SYSTEM_CODE = :c", new MapSqlParameterSource("c", code),
                Integer.class);
        if (n == null || n == 0) {
            throw SysValues.notFound("시스템이 없습니다: " + code);
        }
        MapSqlParameterSource p = new MapSqlParameterSource("c", code).addValue("k", kind).addValue("u", u);
        if (value == null || value.isEmpty()) {
            jdbc.update("DELETE FROM TB_SYS_SECRET WHERE SYSTEM_CODE = :c AND SECRET_KIND = :k", p);
        } else {
            if (value.length() > 1000) {
                throw SysValues.bad("비밀값은 1000자 이내입니다");
            }
            p.addValue("v", cipher.encrypt(value));
            jdbc.update("MERGE INTO TB_SYS_SECRET s USING (SELECT :c C, :k K FROM DUAL) n ON (s.SYSTEM_CODE = n.C AND s.SECRET_KIND = n.K) "
                    + "WHEN MATCHED THEN UPDATE SET s.SECRET_VALUE = :v, s.UPDATED_BY = :u, s.UPDATED_AT = SYSTIMESTAMP "
                    + "WHEN NOT MATCHED THEN INSERT (SYSTEM_CODE, SECRET_KIND, SECRET_VALUE, UPDATED_BY) VALUES (n.C, n.K, :v, :u)", p);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("systemCode", code);
        out.put("kind", kind);
        out.put("stored", value != null && !value.isEmpty());
        return out;
    }

    /** Git account of the system: its username / password (a token wins over a password), else the global values. */
    public Account gitAccount(String code, String globalUser, String globalPassword) {
        Map<String, String> v = values(code);
        String pw = v.get("GIT_TOKEN") != null ? v.get("GIT_TOKEN") : v.get("GIT_PASSWORD");
        if (pw == null) {
            return new Account(v.getOrDefault("GIT_USERNAME", globalUser), globalPassword);
        }
        String user = v.get("GIT_USERNAME");
        if (user == null) {
            user = globalUser != null && !globalUser.isBlank() ? globalUser : v.get("GIT_TOKEN") != null ? "oauth2" : null;
        }
        return new Account(user, pw);
    }

    /** Decrypted value of one kind, or null. */
    public String value(String code, String kind) {
        return values(code).get(kind);
    }

    public Account svnAccount(String code, String globalUser, String globalPassword) {
        Map<String, String> v = values(code);
        return new Account(v.getOrDefault("SVN_USERNAME", globalUser), v.getOrDefault("SVN_PASSWORD", globalPassword));
    }

    private Map<String, String> values(String code) {
        Map<String, String> out = new LinkedHashMap<>();
        if (code == null || code.isBlank()) {
            return out;
        }
        jdbc.query("SELECT SECRET_KIND, SECRET_VALUE FROM TB_SYS_SECRET WHERE SYSTEM_CODE = :c", new MapSqlParameterSource("c", code),
                rs -> {
                    out.put(rs.getString(1), cipher.decrypt(rs.getString(2)));
                });
        return out;
    }
}
