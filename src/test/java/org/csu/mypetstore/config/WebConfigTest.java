package org.csu.mypetstore.config;

import org.csu.mypetstore.security.CsrfInterceptor;
import org.csu.mypetstore.security.LoginInterceptor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.servlet.config.annotation.InterceptorRegistration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * WebConfig 单元测试：用 Mock 的注册表验证拦截器注册顺序与路径范围。
 */
@ExtendWith(MockitoExtension.class)
class WebConfigTest {

    @Mock
    private LoginInterceptor loginInterceptor;

    @Mock
    private CsrfInterceptor csrfInterceptor;

    @Mock
    private InterceptorRegistry registry;

    @Mock
    private InterceptorRegistration loginRegistration;

    @Mock
    private InterceptorRegistration csrfRegistration;

    @Test
    @DisplayName("登录拦截器先于 CSRF 拦截器注册，且各自绑定对应路径")
    void addInterceptors_registersLoginBeforeCsrfWithExpectedPaths() {
        when(registry.addInterceptor(loginInterceptor)).thenReturn(loginRegistration);
        when(registry.addInterceptor(csrfInterceptor)).thenReturn(csrfRegistration);
        WebConfig config = new WebConfig(loginInterceptor, csrfInterceptor);

        config.addInterceptors(registry);

        InOrder order = inOrder(registry);
        order.verify(registry).addInterceptor(loginInterceptor);
        order.verify(registry).addInterceptor(csrfInterceptor);
        verify(loginRegistration).addPathPatterns(WebConfig.PROTECTED_PATHS);
        verify(csrfRegistration).addPathPatterns("/**");
    }

    @Test
    @DisplayName("受保护路径覆盖购物车、订单、支付与退出，公开页面不拦截")
    void protectedPaths_coverPersonalEntriesAndExcludePublicPages() {
        assertThat(WebConfig.PROTECTED_PATHS).contains(
                "/logout",
                "/cart", "/cart/**",
                "/checkout",
                "/payment",
                "/orders", "/orders/**",
                "/order/**",
                "/profile", "/profile/**");
        assertThat(WebConfig.PROTECTED_PATHS).doesNotContain(
                "/", "/index", "/main", "/category", "/product", "/signon");
    }
}
