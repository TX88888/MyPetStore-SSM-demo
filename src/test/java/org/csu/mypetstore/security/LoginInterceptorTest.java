package org.csu.mypetstore.security;

import org.csu.mypetstore.dto.LoginUser;
import org.csu.mypetstore.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * LoginInterceptor 单元测试：不启动 Spring，用 Mock 请求、响应与会话验证
 * 游客跳转、身份复核、会话失效与异常传播。
 */
@ExtendWith(MockitoExtension.class)
class LoginInterceptorTest {

    @Mock
    private UserService userService;

    private LoginInterceptor interceptor;

    @BeforeEach
    void setUp() {
        interceptor = new LoginInterceptor(userService);
    }

    private static MockHttpServletRequest request(String method, String uri) {
        return new MockHttpServletRequest(method, uri);
    }

    private static MockHttpSession loggedInSession(LoginUser loginUser) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SessionKeys.LOGIN_USER, loginUser);
        return session;
    }

    @Test
    @DisplayName("游客 GET 受保护路径时重定向登录页并携带编码后的原始路径与查询串")
    void preHandle_guestGet_redirectsWithEncodedOriginalLocation() throws Exception {
        MockHttpServletRequest request = request("GET", "/orders");
        request.setQueryString("status=PENDING_PAYMENT&page=2");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request, response, new Object());

        assertThat(allowed).isFalse();
        assertThat(response.getRedirectedUrl())
                .isEqualTo("/signon?return=%2Forders%3Fstatus%3DPENDING_PAYMENT%26page%3D2");
        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("无会话访问受保护路径时重定向登录页并携带原始路径")
    void preHandle_withoutSession_redirectsWithOriginalPath() throws Exception {
        MockHttpServletRequest request = request("GET", "/cart");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request, response, new Object());

        assertThat(allowed).isFalse();
        assertThat(response.getRedirectedUrl()).isEqualTo("/signon?return=%2Fcart");
        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("只有游客会话（含 CSRF 令牌但无登录身份）时按未登录处理")
    void preHandle_guestSessionWithoutLoginUser_redirectsToSignon() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SessionKeys.CSRF_TOKEN, "guest-token");
        MockHttpServletRequest request = request("GET", "/orders");
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request, response, new Object());

        assertThat(allowed).isFalse();
        assertThat(response.getRedirectedUrl()).isEqualTo("/signon?return=%2Forders");
        assertThat(session.isInvalid()).isFalse();
        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("游客的非 GET 请求重定向登录页时不携带 return，避免登录后重放写操作")
    void preHandle_guestNonGet_redirectsWithoutReturn() throws Exception {
        MockHttpServletRequest request = request("POST", "/orders");
        request.setQueryString("action=cancel");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request, response, new Object());

        assertThat(allowed).isFalse();
        assertThat(response.getRedirectedUrl()).isEqualTo("/signon");
        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("数据库复核通过时放行，并把最新身份写入请求属性")
    void preHandle_activeCustomer_allowsAndExposesRefreshedUser() throws Exception {
        LoginUser stored = new LoginUser(1L, "alice", "旧显示名");
        LoginUser refreshed = new LoginUser(1L, "alice", "林同学");
        MockHttpSession session = loggedInSession(stored);
        MockHttpServletRequest request = request("GET", "/orders");
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(userService.findActiveCustomer(1L)).thenReturn(Optional.of(refreshed));

        boolean allowed = interceptor.preHandle(request, response, new Object());

        assertThat(allowed).isTrue();
        assertThat(request.getAttribute(SessionKeys.CURRENT_USER_ATTRIBUTE)).isEqualTo(refreshed);
        assertThat(response.getRedirectedUrl()).isNull();
        verify(userService).findActiveCustomer(1L);
    }

    @Test
    @DisplayName("复核不通过（禁用、角色变更或账号不存在）时使会话失效并携带 return 重定向")
    void preHandle_inactiveCustomerOnGet_invalidatesSessionAndRedirects() throws Exception {
        MockHttpSession session = loggedInSession(new LoginUser(1L, "alice", "林同学"));
        MockHttpServletRequest request = request("GET", "/profile");
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(userService.findActiveCustomer(1L)).thenReturn(Optional.empty());

        boolean allowed = interceptor.preHandle(request, response, new Object());

        assertThat(allowed).isFalse();
        assertThat(session.isInvalid()).isTrue();
        assertThat(response.getRedirectedUrl()).isEqualTo("/signon?return=%2Fprofile");
    }

    @Test
    @DisplayName("复核不通过的非 GET 请求使会话失效并重定向登录页，不携带 return")
    void preHandle_inactiveCustomerOnPost_invalidatesSessionWithoutReturn() throws Exception {
        MockHttpSession session = loggedInSession(new LoginUser(1L, "alice", "林同学"));
        MockHttpServletRequest request = request("POST", "/cart");
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(userService.findActiveCustomer(1L)).thenReturn(Optional.empty());

        boolean allowed = interceptor.preHandle(request, response, new Object());

        assertThat(allowed).isFalse();
        assertThat(session.isInvalid()).isTrue();
        assertThat(response.getRedirectedUrl()).isEqualTo("/signon");
    }

    @Test
    @DisplayName("存在上下文路径时，return 只保留站内相对路径与查询串")
    void preHandle_withContextPath_stripsContextPathFromReturn() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/app/orders");
        request.setContextPath("/app");
        request.setQueryString("page=2");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request, response, new Object());

        assertThat(allowed).isFalse();
        assertThat(response.getRedirectedUrl()).isEqualTo("/signon?return=%2Forders%3Fpage%3D2");
    }

    @Test
    @DisplayName("复核时数据库异常原样抛出，不清理会话也不重定向")
    void preHandle_repositoryFailure_propagatesWithoutTouchingSession() {
        MockHttpSession session = loggedInSession(new LoginUser(1L, "alice", "林同学"));
        MockHttpServletRequest request = request("GET", "/orders");
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(userService.findActiveCustomer(1L)).thenThrow(new IllegalStateException("db down"));

        assertThatThrownBy(() -> interceptor.preHandle(request, response, new Object()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("db down");
        assertThat(session.isInvalid()).isFalse();
        assertThat(response.getRedirectedUrl()).isNull();
    }
}
