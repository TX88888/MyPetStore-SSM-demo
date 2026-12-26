package org.csu.mypetstore.template;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 登录页模板测试：直接渲染 templates/SignonForm.html，校验表单字段、隐藏域、
 * 错误回渲转义与按 FR-U-01 移除的原型模块，不启动 Spring、不依赖数据库。
 */
class SignonFormTemplateTest {

    private SpringTemplateEngine templateEngine;

    @BeforeEach
    void setUp() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding("UTF-8");

        templateEngine = new SpringTemplateEngine();
        templateEngine.setTemplateResolver(resolver);
    }

    private String render(String username, String returnUrl, String error) {
        Context context = new Context();
        context.setVariable("username", username);
        context.setVariable("returnUrl", returnUrl);
        context.setVariable("_csrf", "csrf-token-1");
        context.setVariable("error", error);
        return templateEngine.process("SignonForm", context);
    }

    @Test
    @DisplayName("登录表单提交到 POST /signon，携带 CSRF、return 与用户名输入约束")
    void signonForm_rendersFormFieldsAndHiddenInputs() {
        String html = render("alice", "/orders?status=PAID", null);

        assertThat(html)
                .contains("<title>MyPetStore | 登录</title>")
                .contains("<form action=\"/signon\" method=\"post\">")
                .contains("name=\"_csrf\" value=\"csrf-token-1\"")
                .contains("name=\"return\" value=\"/orders?status=PAID\"")
                .contains("value=\"alice\"")
                .contains("maxlength=\"50\"")
                .contains("autocomplete=\"username\"")
                .contains("autocomplete=\"current-password\"")
                .contains("登录并进入商城");
        assertThat(html)
                .containsPattern("<input(?=[^>]*id=\"username\")(?=[^>]*maxlength=\"50\")[^>]*>")
                .containsPattern("<input(?=[^>]*id=\"password\")(?![^>]*value=)[^>]*>");
    }

    @Test
    @DisplayName("失败回渲：显示统一错误文案、回显并转义用户名、不回显密码")
    void signonForm_withError_showsAlertAndEscapesUsername() {
        Context context = new Context();
        context.setVariable("username", "<script>alert(1)</script>");
        context.setVariable("returnUrl", "/main");
        context.setVariable("_csrf", "csrf-token-1");
        context.setVariable("error", "账号或密码错误，或账号不可用");
        context.setVariable("password", "wrong-secret");

        String html = templateEngine.process("SignonForm", context);

        assertThat(html)
                .contains("class=\"account-error\" role=\"alert\"")
                .contains("账号或密码错误，或账号不可用")
                .contains("&lt;script&gt;alert(1)&lt;/script&gt;")
                .doesNotContain("<script>alert(1)</script>")
                .doesNotContain("wrong-secret");
        assertThat(html)
                .containsPattern("<input(?=[^>]*id=\"password\")(?![^>]*value=)[^>]*>");
    }

    @Test
    @DisplayName("无错误时不渲染错误提示块")
    void signonForm_withoutError_omitsAlert() {
        String html = render("", "/main", null);

        assertThat(html)
                .doesNotContain("account-error")
                .doesNotContain("role=\"alert\"")
                .doesNotContain("账号或密码错误");
    }

    @Test
    @DisplayName("按 FR-U-01 移除验证码、记住登录、找回密码、第三方登录与未支撑的承诺文案")
    void signonForm_removesUnsupportedPrototypeModules() {
        String html = render("alice", "/main", null);

        assertThat(html)
                .doesNotContain("验证码")
                .doesNotContain("validationCode")
                .doesNotContain("captchaImage")
                .doesNotContain("refreshCaptcha")
                .doesNotContain("换一张")
                .doesNotContain("记住登录")
                .doesNotContain("忘记密码")
                .doesNotContain("微信")
                .doesNotContain("GitHub")
                .doesNotContain("微博")
                .doesNotContain("用户协议")
                .doesNotContain("隐私政策")
                .doesNotContain("注册")
                .doesNotContain("收藏")
                .doesNotContain("专属养宠推荐")
                .doesNotContain("7 DAYS")
                .doesNotContain("24H")
                .doesNotContain("<script");
    }

    @Test
    @DisplayName("保留品牌回首页入口、游客继续逛逛链接与登录后可查看内容说明")
    void signonForm_rendersGuestLinkAndScopedCopy() {
        String html = render("", "/main", null);

        assertThat(html)
                .contains("<a class=\"account-login-brand\" href=\"/main\">")
                .contains("登录后可查看本人的订单与购物车。")
                .contains("<a class=\"account-guest-link\" href=\"/main\">暂不登录，先逛逛商城 →</a>");
    }
}
