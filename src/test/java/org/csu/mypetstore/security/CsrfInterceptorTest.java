package org.csu.mypetstore.security;

import org.csu.mypetstore.exception.ForbiddenException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * CsrfInterceptor 单元测试：验证安全方法放行、写方法令牌校验与会话失效拒绝。
 */
class CsrfInterceptorTest {

    private CsrfInterceptor interceptor;

    @BeforeEach
    void setUp() {
        interceptor = new CsrfInterceptor(new CsrfTokenManager());
    }

    private static MockHttpServletRequest request(String method, MockHttpSession session, String token) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, "/cart");
        if (session != null) {
            request.setSession(session);
        }
        if (token != null) {
            request.addParameter(CsrfTokenManager.PARAMETER_NAME, token);
        }
        return request;
    }

    private static MockHttpSession sessionWithToken(String token) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SessionKeys.CSRF_TOKEN, token);
        return session;
    }

    @Test
    @DisplayName("GET、HEAD、OPTIONS 直接放行，且不创建会话")
    void preHandle_safeMethods_passWithoutCreatingSession() {
        for (String method : List.of("GET", "HEAD", "OPTIONS")) {
            MockHttpServletRequest request = request(method, null, null);

            boolean allowed = interceptor.preHandle(request, new MockHttpServletResponse(), new Object());

            assertThat(allowed).isTrue();
            assertThat(request.getSession(false)).isNull();
        }
    }

    @Test
    @DisplayName("提交与会话一致的令牌时放行")
    void preHandle_validToken_allowsRequest() {
        MockHttpSession session = sessionWithToken("token-1");

        boolean allowed = interceptor.preHandle(
                request("POST", session, "token-1"), new MockHttpServletResponse(), new Object());

        assertThat(allowed).isTrue();
    }

    @Test
    @DisplayName("写请求缺失令牌时抛出 403 异常")
    void preHandle_missingToken_throwsForbidden() {
        MockHttpSession session = sessionWithToken("token-1");

        assertThatThrownBy(() -> interceptor.preHandle(
                request("POST", session, null), new MockHttpServletResponse(), new Object()))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage(CsrfInterceptor.FAILURE_MESSAGE);
    }

    @Test
    @DisplayName("写请求令牌不匹配时抛出 403 异常")
    void preHandle_wrongToken_throwsForbidden() {
        MockHttpSession session = sessionWithToken("token-1");

        assertThatThrownBy(() -> interceptor.preHandle(
                request("POST", session, "token-2"), new MockHttpServletResponse(), new Object()))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage(CsrfInterceptor.FAILURE_MESSAGE);
    }

    @Test
    @DisplayName("无会话的写请求即使提交令牌也抛出 403 异常")
    void preHandle_noSession_throwsForbidden() {
        assertThatThrownBy(() -> interceptor.preHandle(
                request("POST", null, "token-1"), new MockHttpServletResponse(), new Object()))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage(CsrfInterceptor.FAILURE_MESSAGE);
    }

    @Test
    @DisplayName("会话尚未生成令牌时写请求被拒绝")
    void preHandle_sessionWithoutToken_throwsForbidden() {
        MockHttpSession session = new MockHttpSession();

        assertThatThrownBy(() -> interceptor.preHandle(
                request("POST", session, "token-1"), new MockHttpServletResponse(), new Object()))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage(CsrfInterceptor.FAILURE_MESSAGE);
    }

    @Test
    @DisplayName("使用其他会话的令牌不能通过校验")
    void preHandle_tokenFromAnotherSession_throwsForbidden() {
        MockHttpSession session = sessionWithToken("session-b-token");

        assertThatThrownBy(() -> interceptor.preHandle(
                request("POST", session, "session-a-token"), new MockHttpServletResponse(), new Object()))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage(CsrfInterceptor.FAILURE_MESSAGE);
    }

    @Test
    @DisplayName("PUT、DELETE、PATCH 同样要求有效令牌")
    void preHandle_otherWriteMethods_requireValidToken() {
        MockHttpSession session = sessionWithToken("token-1");
        for (String method : List.of("PUT", "DELETE", "PATCH")) {
            assertThatThrownBy(() -> interceptor.preHandle(
                    request(method, session, "token-2"), new MockHttpServletResponse(), new Object()))
                    .isInstanceOf(ForbiddenException.class)
                    .hasMessage(CsrfInterceptor.FAILURE_MESSAGE);
            assertThat(interceptor.preHandle(
                    request(method, session, "token-1"), new MockHttpServletResponse(), new Object()))
                    .isTrue();
        }
    }
}
