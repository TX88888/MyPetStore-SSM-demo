package org.csu.mypetstore.config;

import org.csu.mypetstore.security.CsrfInterceptor;
import org.csu.mypetstore.security.LoginInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web 层拦截器注册：先登录检查受保护入口，再对所有路径的写请求做 CSRF 校验。
 * 顺序保证游客访问受保护入口时先被引导登录，而不是直接得到 403；
 * 公开路径（首页、分类、商品、登录页、静态资源与错误页）不做登录拦截。
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    /** 需要登录且每次请求复核身份的用户端入口，覆盖后续购物车、订单与支付模块。 */
    static final String[] PROTECTED_PATHS = {
            "/logout",
            "/cart", "/cart/**",
            "/checkout",
            "/payment",
            "/orders", "/orders/**",
            "/order/**",
            "/profile", "/profile/**"
    };

    private final LoginInterceptor loginInterceptor;

    private final CsrfInterceptor csrfInterceptor;

    public WebConfig(LoginInterceptor loginInterceptor, CsrfInterceptor csrfInterceptor) {
        this.loginInterceptor = loginInterceptor;
        this.csrfInterceptor = csrfInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginInterceptor).addPathPatterns(PROTECTED_PATHS);
        registry.addInterceptor(csrfInterceptor).addPathPatterns("/**");
    }
}
