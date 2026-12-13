package com.testmanager.analyzer.exec.env;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.junit.jupiter.api.Test;

class LoginRulesTest {

    private static final String ABC = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"; // SHA-256("abc")

    @Test
    void passwordTransforms() {
        assertThat(LoginRules.password("NONE", "a", "bc")).isEqualTo("bc");
        assertThat(LoginRules.password(null, "a", "bc")).isEqualTo("bc");
        assertThat(LoginRules.password("SHA256_HEX", "x", "abc")).isEqualTo(ABC);
        assertThat(LoginRules.password("SHA256_ID_HEX", "a", "bc")).isEqualTo(ABC);
        // cpms Login.jsp: Base64.encode(CryptoJS SHA256(id + pw).toString())
        assertThat(LoginRules.password("SHA256_ID_B64", "a", "bc"))
                .isEqualTo(Base64.getEncoder().encodeToString(ABC.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void loginFailureJudgement() {
        // cpms: wrong password -> 302 /loginFailure.do
        assertThat(LoginRules.failure(302, "/loginFailure.do", "http://h/loginCheck.do", "", null)).contains("실패 화면");
        assertThat(LoginRules.failure(200, null, "http://h/loginCheck.do", "<input type=\"password\" name=\"pw\">", null))
                .contains("로그인 화면");
        assertThat(LoginRules.failure(200, null, "http://h/x", "비밀번호가 일치하지 않습니다", "일치하지")).contains("실패 문구");
        assertThat(LoginRules.failure(500, null, "http://h/x", "", null)).isEqualTo("HTTP 500");
        assertThat(LoginRules.failure(302, "/main.do", "http://h/loginCheck.do", "", null)).isNull();
    }
}
