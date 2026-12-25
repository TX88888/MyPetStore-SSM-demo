package org.csu.mypetstore.dto;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

class SafeReturnUrlTest {

    private static String pathOf(String raw) {
        return SafeReturnUrl.parse(raw).path();
    }

    @Test
    @DisplayName("缺失或空白返回地址回退到首页")
    void parse_missingValue_fallsBackToDefault() {
        assertAll(
                () -> assertThat(pathOf(null)).isEqualTo(SafeReturnUrl.DEFAULT_PATH),
                () -> assertThat(pathOf("")).isEqualTo(SafeReturnUrl.DEFAULT_PATH),
                () -> assertThat(pathOf("   ")).isEqualTo(SafeReturnUrl.DEFAULT_PATH),
                () -> assertThat(pathOf("\t\n")).isEqualTo(SafeReturnUrl.DEFAULT_PATH));
    }

    @Test
    @DisplayName("站内相对路径按原值保留")
    void parse_siteRelativePaths_arePreserved() {
        assertAll(
                () -> assertThat(pathOf("/main")).isEqualTo("/main"),
                () -> assertThat(pathOf("/product?id=1")).isEqualTo("/product?id=1"),
                () -> assertThat(pathOf("/category?categoryId=1&page=2"))
                        .isEqualTo("/category?categoryId=1&page=2"),
                () -> assertThat(pathOf("/orders")).isEqualTo("/orders"),
                () -> assertThat(pathOf("/product?id=1#detail")).isEqualTo("/product?id=1#detail"),
                () -> assertThat(pathOf("/")).isEqualTo("/"));
    }

    @Test
    @DisplayName("返回地址去除首尾空白后保留")
    void parse_surroundingWhitespace_isStripped() {
        assertThat(pathOf("  /product?id=1  ")).isEqualTo("/product?id=1");
    }

    @Test
    @DisplayName("外部绝对地址或缺少前导斜杠回退到首页")
    void parse_externalUrl_fallsBackToDefault() {
        assertAll(
                () -> assertThat(pathOf("https://evil.example/phish")).isEqualTo(SafeReturnUrl.DEFAULT_PATH),
                () -> assertThat(pathOf("http://evil.example")).isEqualTo(SafeReturnUrl.DEFAULT_PATH),
                () -> assertThat(pathOf("javascript:alert(1)")).isEqualTo(SafeReturnUrl.DEFAULT_PATH),
                () -> assertThat(pathOf("main")).isEqualTo(SafeReturnUrl.DEFAULT_PATH));
    }

    @Test
    @DisplayName("协议相对地址回退到首页")
    void parse_protocolRelativeUrl_fallsBackToDefault() {
        assertAll(
                () -> assertThat(pathOf("//evil.example/main")).isEqualTo(SafeReturnUrl.DEFAULT_PATH),
                () -> assertThat(pathOf("//evil.example")).isEqualTo(SafeReturnUrl.DEFAULT_PATH));
    }

    @Test
    @DisplayName("含反斜杠的地址回退到首页")
    void parse_backslash_fallsBackToDefault() {
        assertAll(
                () -> assertThat(pathOf("/\\evil.example")).isEqualTo(SafeReturnUrl.DEFAULT_PATH),
                () -> assertThat(pathOf("/main\\..\\evil")).isEqualTo(SafeReturnUrl.DEFAULT_PATH));
    }

    @Test
    @DisplayName("含空白或控制字符的地址回退到首页")
    void parse_whitespaceOrControlChars_fallBackToDefault() {
        assertAll(
                () -> assertThat(pathOf("/product id=1")).isEqualTo(SafeReturnUrl.DEFAULT_PATH),
                () -> assertThat(pathOf("/main?next=/a b")).isEqualTo(SafeReturnUrl.DEFAULT_PATH),
                () -> assertThat(pathOf("/ma\u0000in")).isEqualTo(SafeReturnUrl.DEFAULT_PATH),
                () -> assertThat(pathOf("/ma\tin")).isEqualTo(SafeReturnUrl.DEFAULT_PATH),
                () -> assertThat(pathOf("/ma\nin")).isEqualTo(SafeReturnUrl.DEFAULT_PATH),
                () -> assertThat(pathOf("/main\u007f")).isEqualTo(SafeReturnUrl.DEFAULT_PATH));
    }

    @Test
    @DisplayName("指向登录或退出路由的地址回退到首页")
    void parse_authRoutes_fallBackToDefault() {
        assertAll(
                () -> assertThat(pathOf("/signon")).isEqualTo(SafeReturnUrl.DEFAULT_PATH),
                () -> assertThat(pathOf("/signon?return=/main")).isEqualTo(SafeReturnUrl.DEFAULT_PATH),
                () -> assertThat(pathOf("/signon#top")).isEqualTo(SafeReturnUrl.DEFAULT_PATH),
                () -> assertThat(pathOf("/logout")).isEqualTo(SafeReturnUrl.DEFAULT_PATH),
                () -> assertThat(pathOf("/logout?x=1")).isEqualTo(SafeReturnUrl.DEFAULT_PATH));
    }
}
