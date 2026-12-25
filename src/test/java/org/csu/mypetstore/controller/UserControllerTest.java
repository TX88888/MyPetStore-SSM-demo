package org.csu.mypetstore.controller;

import org.csu.mypetstore.dto.LoginUser;
import org.csu.mypetstore.dto.SignonParams;
import org.csu.mypetstore.security.CsrfTokenManager;
import org.csu.mypetstore.security.SessionKeys;
import org.csu.mypetstore.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.View;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.util.Locale;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * UserController 纯单元测试：Mockito 模拟 UserService，MockMvc 只验证路由、
 * 状态码、视图名、Model 与会话变化，不启动 Spring、不渲染模板、不连数据库。
 */
@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;

    private CsrfTokenManager csrfTokenManager;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        csrfTokenManager = new CsrfTokenManager();
        UserController controller = new UserController(userService, csrfTokenManager);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new PageExceptionHandler(), new GlobalModelAdvice(csrfTokenManager))
                .setViewResolvers(noOpViewResolver())
                .build();
    }

    /** 只校验视图名，不真正渲染模板；redirect: 前缀仍由父类交给 RedirectView 处理。 */
    private static InternalResourceViewResolver noOpViewResolver() {
        return new InternalResourceViewResolver() {
            @Override
            protected View loadView(String viewName, Locale locale) {
                return (model, request, response) -> {
                };
            }
        };
    }

    private static MockHttpSession loggedInSession() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SessionKeys.LOGIN_USER, new LoginUser(1L, "alice", "林同学"));
        return session;
    }

    @Test
    @DisplayName("登录页按返回地址白名单回填 returnUrl，并生成 CSRF 令牌")
    void signonForm_rendersWithSafeReturnUrlAndCsrfToken() throws Exception {
        mockMvc.perform(get("/signon"))
                .andExpect(status().isOk())
                .andExpect(view().name("SignonForm"))
                .andExpect(model().attribute("returnUrl", "/main"))
                .andExpect(model().attributeExists("_csrf"));

        mockMvc.perform(get("/signon").param("return", "/product?id=1"))
                .andExpect(status().isOk())
                .andExpect(view().name("SignonForm"))
                .andExpect(model().attribute("returnUrl", "/product?id=1"));

        mockMvc.perform(get("/signon").param("return", "https://evil.example/x"))
                .andExpect(status().isOk())
                .andExpect(view().name("SignonForm"))
                .andExpect(model().attribute("returnUrl", "/main"));

        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("已登录访问登录页时直接重定向到安全返回地址")
    void signonForm_whenAlreadyLoggedIn_redirectsToSafeReturnUrl() throws Exception {
        MockHttpSession session = loggedInSession();

        mockMvc.perform(get("/signon").session(session).param("return", "/category?categoryId=1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/category?categoryId=1"));

        mockMvc.perform(get("/signon").session(session).param("return", "//evil.example"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/main"));

        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("登录成功写入最小身份、更换会话标识与 CSRF 令牌，并重定向到返回页")
    void signon_success_rotatesSessionAndRedirectsToReturnUrl() throws Exception {
        LoginUser loginUser = new LoginUser(1L, "alice", "林同学");
        when(userService.authenticate(any())).thenReturn(Optional.of(loginUser));
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SessionKeys.CSRF_TOKEN, "stale-token");
        String sessionIdBefore = session.getId();

        mockMvc.perform(post("/signon").session(session)
                        .param("username", "  alice  ")
                        .param("password", " p@ss word ")
                        .param("return", "/product?id=1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/product?id=1"));

        ArgumentCaptor<SignonParams> captor = ArgumentCaptor.forClass(SignonParams.class);
        verify(userService).authenticate(captor.capture());
        assertThat(captor.getValue().username()).isEqualTo("alice");
        assertThat(captor.getValue().password()).isEqualTo(" p@ss word ");
        assertThat(session.getAttribute(SessionKeys.LOGIN_USER)).isEqualTo(loginUser);
        assertThat(session.getId()).isNotEqualTo(sessionIdBefore);
        assertThat(session.getAttribute(SessionKeys.CSRF_TOKEN)).isNotEqualTo("stale-token");
    }

    @Test
    @DisplayName("登录成功但返回地址非法时重定向到首页")
    void signon_success_withUnsafeReturn_redirectsToMain() throws Exception {
        when(userService.authenticate(any()))
                .thenReturn(Optional.of(new LoginUser(2L, "bob", "陈同学")));

        mockMvc.perform(post("/signon")
                        .param("username", "bob")
                        .param("password", "secret")
                        .param("return", "//evil.example"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/main"));
    }

    @Test
    @DisplayName("登录失败回渲登录页：统一文案、回显用户名与安全返回地址，不写入身份且不含密码")
    void signon_failure_rerendersFormWithUniformMessageAndSafeInput() throws Exception {
        when(userService.authenticate(any())).thenReturn(Optional.empty());

        MvcResult result = mockMvc.perform(post("/signon")
                        .param("username", "  alice  ")
                        .param("password", "wrong-secret")
                        .param("return", "/orders"))
                .andExpect(status().isOk())
                .andExpect(view().name("SignonForm"))
                .andExpect(model().attribute("error", "账号或密码错误，或账号不可用"))
                .andExpect(model().attribute("username", "alice"))
                .andExpect(model().attribute("returnUrl", "/orders"))
                .andExpect(model().attributeDoesNotExist("password"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertThat(session == null ? null : session.getAttribute(SessionKeys.LOGIN_USER)).isNull();

        mockMvc.perform(post("/signon")
                        .param("username", "alice")
                        .param("password", "wrong-secret")
                        .param("return", "https://evil.example"))
                .andExpect(status().isOk())
                .andExpect(view().name("SignonForm"))
                .andExpect(model().attribute("returnUrl", "/main"));
    }

    @Test
    @DisplayName("用户名或密码缺失、超长时返回 400，不调用认证服务")
    void signon_invalidParams_returns400WithoutCallingService() throws Exception {
        mockMvc.perform(post("/signon").param("username", "   ").param("password", "x"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error/400"))
                .andExpect(model().attribute("message", "用户名不能为空"));

        mockMvc.perform(post("/signon").param("username", "alice").param("password", ""))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error/400"))
                .andExpect(model().attribute("message", "密码不能为空"));

        mockMvc.perform(post("/signon").param("username", "a".repeat(51)).param("password", "x"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error/400"))
                .andExpect(model().attribute("message", "用户名最长 50 字符"));

        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("已登录用户退出后会话失效并重定向到首页")
    void logout_whenLoggedIn_invalidatesSessionAndRedirectsToMain() throws Exception {
        MockHttpSession session = loggedInSession();

        mockMvc.perform(post("/logout").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/main"));

        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    @DisplayName("未登录或以游客会话退出时不破坏会话，直接回到登录页")
    void logout_withoutLogin_redirectsToSignon() throws Exception {
        mockMvc.perform(post("/logout"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/signon"));

        MockHttpSession guestSession = new MockHttpSession();
        guestSession.setAttribute(SessionKeys.CSRF_TOKEN, "guest-token");
        mockMvc.perform(post("/logout").session(guestSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/signon"));

        assertThat(guestSession.isInvalid()).isFalse();
    }

    @Test
    @DisplayName("GET /logout 不被接受，退出只能通过 POST 发起")
    void logout_getMethod_isRejected() throws Exception {
        mockMvc.perform(get("/logout"))
                .andExpect(status().isMethodNotAllowed());
    }
}
