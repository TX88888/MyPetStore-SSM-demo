package org.csu.mypetstore.controller;

import org.csu.mypetstore.dto.LoginUser;
import org.csu.mypetstore.security.CsrfTokenManager;
import org.csu.mypetstore.security.SessionKeys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

class GlobalModelAdviceTest {

    private MockHttpServletRequest request;

    private GlobalModelAdvice advice;

    @BeforeEach
    void setUp() {
        request = new MockHttpServletRequest();
        advice = new GlobalModelAdvice(new CsrfTokenManager());
    }

    @Test
    @DisplayName("没有会话时当前用户为空且不主动创建会话")
    void currentUser_withoutSession_returnsNullAndKeepsNoSession() {
        assertAll(
                () -> assertThat(advice.currentUser(request)).isNull(),
                () -> assertThat(request.getSession(false)).isNull());
    }

    @Test
    @DisplayName("会话中没有登录身份时当前用户为空")
    void currentUser_sessionWithoutLoginUser_returnsNull() {
        request.setSession(new MockHttpSession());

        assertThat(advice.currentUser(request)).isNull();
    }

    @Test
    @DisplayName("已登录时从会话返回最小身份")
    void currentUser_sessionWithLoginUser_returnsLoginUser() {
        MockHttpSession session = new MockHttpSession();
        LoginUser stored = new LoginUser(1L, "alice", "林同学");
        session.setAttribute(SessionKeys.LOGIN_USER, stored);
        request.setSession(session);

        assertThat(advice.currentUser(request)).isSameAs(stored);
    }

    @Test
    @DisplayName("请求属性中经复核的身份优先于会话身份")
    void currentUser_refreshedAttribute_takesPrecedence() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SessionKeys.LOGIN_USER, new LoginUser(1L, "alice", "旧名字"));
        request.setSession(session);
        LoginUser refreshed = new LoginUser(1L, "alice", "新名字");
        request.setAttribute(SessionKeys.CURRENT_USER_ATTRIBUTE, refreshed);

        assertThat(advice.currentUser(request)).isSameAs(refreshed);
    }

    @Test
    @DisplayName("CSRF 令牌属性首次访问时生成并写入会话，之后复用同一值")
    void csrfToken_createsOnceAndReuses() {
        String first = advice.csrfToken(request);
        String second = advice.csrfToken(request);

        assertAll(
                () -> assertThat(first).isNotBlank(),
                () -> assertThat(second).isEqualTo(first),
                () -> assertThat(request.getSession(false).getAttribute(SessionKeys.CSRF_TOKEN))
                        .isEqualTo(first));
    }
}
