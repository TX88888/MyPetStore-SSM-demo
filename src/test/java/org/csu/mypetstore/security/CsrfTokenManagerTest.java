package org.csu.mypetstore.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

class CsrfTokenManagerTest {

    private CsrfTokenManager csrfTokenManager;

    private MockHttpSession session;

    @BeforeEach
    void setUp() {
        csrfTokenManager = new CsrfTokenManager();
        session = new MockHttpSession();
    }

    @Test
    @DisplayName("首次获取时生成令牌并写入会话")
    void getOrCreateToken_whenAbsent_generatesAndStoresToken() {
        String token = csrfTokenManager.getOrCreateToken(session);

        assertAll(
                () -> assertThat(token).isNotBlank(),
                () -> assertThat(session.getAttribute(SessionKeys.CSRF_TOKEN)).isEqualTo(token));
    }

    @Test
    @DisplayName("同一会话重复获取返回同一令牌")
    void getOrCreateToken_whenPresent_returnsSameToken() {
        String first = csrfTokenManager.getOrCreateToken(session);
        String second = csrfTokenManager.getOrCreateToken(session);

        assertThat(second).isEqualTo(first);
    }

    @Test
    @DisplayName("不同会话生成的令牌不同且长度充足")
    void getOrCreateToken_differentSessions_generateDistinctTokens() {
        String first = csrfTokenManager.getOrCreateToken(session);
        String second = csrfTokenManager.getOrCreateToken(new MockHttpSession());

        assertAll(
                () -> assertThat(second).isNotEqualTo(first),
                () -> assertThat(first).hasSizeGreaterThanOrEqualTo(40));
    }

    @Test
    @DisplayName("续期令牌覆盖会话中的旧值")
    void renewToken_replacesStoredToken() {
        String oldToken = csrfTokenManager.getOrCreateToken(session);

        String newToken = csrfTokenManager.renewToken(session);

        assertAll(
                () -> assertThat(newToken).isNotEqualTo(oldToken),
                () -> assertThat(session.getAttribute(SessionKeys.CSRF_TOKEN)).isEqualTo(newToken),
                () -> assertThat(csrfTokenManager.isValid(session, oldToken)).isFalse(),
                () -> assertThat(csrfTokenManager.isValid(session, newToken)).isTrue());
    }

    @Test
    @DisplayName("提交与会话一致的令牌时校验通过")
    void isValid_matchingToken_returnsTrue() {
        String token = csrfTokenManager.getOrCreateToken(session);

        assertThat(csrfTokenManager.isValid(session, token)).isTrue();
    }

    @Test
    @DisplayName("令牌篡改、缺失或会话为空时校验失败")
    void isValid_mismatchedOrMissingToken_returnsFalse() {
        String token = csrfTokenManager.getOrCreateToken(session);

        assertAll(
                () -> assertThat(csrfTokenManager.isValid(session, "tampered-" + token)).isFalse(),
                () -> assertThat(csrfTokenManager.isValid(session, token.substring(1))).isFalse(),
                () -> assertThat(csrfTokenManager.isValid(session, "")).isFalse(),
                () -> assertThat(csrfTokenManager.isValid(session, null)).isFalse(),
                () -> assertThat(csrfTokenManager.isValid(null, token)).isFalse(),
                () -> assertThat(csrfTokenManager.isValid(new MockHttpSession(), token)).isFalse());
    }
}
