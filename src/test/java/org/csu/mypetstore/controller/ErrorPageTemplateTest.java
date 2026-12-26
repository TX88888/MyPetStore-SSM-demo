package org.csu.mypetstore.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 错误页模板测试：直接渲染 templates/error 下的模板，校验解析与文案回退，
 * 不启动 Spring、不依赖数据库。
 */
class ErrorPageTemplateTest {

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

    @Test
    @DisplayName("400 页面展示异常携带的提示文案")
    void badRequestPage_showsMessage() {
        Context context = new Context();
        context.setVariable("message", "categoryId 格式非法");

        String html = templateEngine.process("error/400", context);

        assertThat(html)
                .contains("请求参数有误")
                .contains("categoryId 格式非法");
    }

    @Test
    @DisplayName("404 页面无提示时展示默认文案，保证错误页自身不报错")
    void notFoundPage_fallsBackToDefaultMessage() {
        String html = templateEngine.process("error/404", new Context());

        assertThat(html)
                .contains("页面或分类不可用")
                .contains("你访问的页面不存在，或该分类已不可用");
    }

    @Test
    @DisplayName("403 页面无提示时展示默认无权操作文案，保证错误页自身不报错")
    void forbiddenPage_fallsBackToDefaultMessage() {
        String html = templateEngine.process("error/403", new Context());

        assertThat(html)
                .contains("无权操作")
                .contains("当前账号无权执行该操作，或页面校验已失效，请重新登录或刷新页面后重试。")
                .contains("<a class=\"member-link\" href=\"/signon\">会员登录 <span>→</span></a>")
                .contains("href=\"/orders\">我的</a>")
                .doesNotContain("action=\"/logout\"");
    }

    @Test
    @DisplayName("403 页面展示异常携带的安全提示文案")
    void forbiddenPage_showsMessage() {
        Context context = new Context();
        context.setVariable("message", "表单校验失败，请刷新页面后重试");

        String html = templateEngine.process("error/403", context);

        assertThat(html).contains("表单校验失败，请刷新页面后重试");
    }
}
