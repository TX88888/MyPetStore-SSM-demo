package org.csu.mypetstore.dto;

import org.csu.mypetstore.exception.BadRequestException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;

class SignonParamsTest {

    @Test
    @DisplayName("合法用户名与密码按规则保留")
    void parse_validValues_keepsUsernameTrimmedAndPasswordRaw() {
        SignonParams params = SignonParams.parse("  alice  ", " p@ss word ");

        assertAll(
                () -> assertThat(params.username()).isEqualTo("alice"),
                () -> assertThat(params.password()).isEqualTo(" p@ss word "));
    }

    @Test
    @DisplayName("用户名只去除首尾空白，保留内部空白")
    void parse_usernameWithInnerWhitespace_onlyStripsEnds() {
        assertThat(SignonParams.parse("\t 林 同学 \n", "secret").username()).isEqualTo("林 同学");
    }

    @Test
    @DisplayName("空白密码不被去除，仍按原值保留")
    void parse_whitespaceOnlyPassword_isNotTrimmed() {
        SignonParams params = SignonParams.parse("alice", "   ");

        assertThat(params.password()).isEqualTo("   ");
    }

    @Test
    @DisplayName("用户名恰好 50 字符被接受")
    void parse_usernameAtMaxLength_isAccepted() {
        String username = "a".repeat(SignonParams.MAX_USERNAME_LENGTH);

        assertThat(SignonParams.parse(username, "secret").username())
                .hasSize(SignonParams.MAX_USERNAME_LENGTH);
    }

    @Test
    @DisplayName("用户名超过 50 字符时返回 400")
    void parse_usernameTooLong_isRejected() {
        String username = "a".repeat(SignonParams.MAX_USERNAME_LENGTH + 1);

        assertThatThrownBy(() -> SignonParams.parse(username, "secret"))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("用户名最长 50 字符");
    }

    @Test
    @DisplayName("用户名长度按字符数计算，补充平面字符计为一个字符")
    void parse_usernameLength_countsCodePoints() {
        String username = "🐶".repeat(SignonParams.MAX_USERNAME_LENGTH);

        assertThat(SignonParams.parse(username, "secret").username()).isEqualTo(username);
    }

    @Test
    @DisplayName("用户名为 null、空串或空白时返回 400")
    void parse_missingUsername_isRejected() {
        assertAll(
                () -> assertThatThrownBy(() -> SignonParams.parse(null, "secret"))
                        .isInstanceOf(BadRequestException.class)
                        .hasMessage("用户名不能为空"),
                () -> assertThatThrownBy(() -> SignonParams.parse("", "secret"))
                        .isInstanceOf(BadRequestException.class)
                        .hasMessage("用户名不能为空"),
                () -> assertThatThrownBy(() -> SignonParams.parse("   ", "secret"))
                        .isInstanceOf(BadRequestException.class)
                        .hasMessage("用户名不能为空"));
    }

    @Test
    @DisplayName("密码为 null 或空串时返回 400")
    void parse_missingPassword_isRejected() {
        assertAll(
                () -> assertThatThrownBy(() -> SignonParams.parse("alice", null))
                        .isInstanceOf(BadRequestException.class)
                        .hasMessage("密码不能为空"),
                () -> assertThatThrownBy(() -> SignonParams.parse("alice", ""))
                        .isInstanceOf(BadRequestException.class)
                        .hasMessage("密码不能为空"));
    }

    @Test
    @DisplayName("toString 不输出明文密码")
    void toString_masksPassword() {
        String text = SignonParams.parse("alice", "SuperSecret!").toString();

        assertAll(
                () -> assertThat(text).contains("alice"),
                () -> assertThat(text).contains("password=***"),
                () -> assertThat(text).doesNotContain("SuperSecret!"));
    }
}
