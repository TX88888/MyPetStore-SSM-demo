package org.csu.mypetstore.dto;

import org.csu.mypetstore.exception.BadRequestException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;

class ProductPageParamsTest {

    private static Long idOf(String raw) {
        return ProductPageParams.parse(raw).id();
    }

    @Test
    @DisplayName("合法 id 被解析为正数 Long")
    void parse_validId_returnsLong() {
        assertAll(
                () -> assertThat(idOf("1")).isEqualTo(1L),
                () -> assertThat(idOf("101")).isEqualTo(101L),
                () -> assertThat(idOf(Long.toString(Long.MAX_VALUE))).isEqualTo(Long.MAX_VALUE));
    }

    @Test
    @DisplayName("id 为 null 或空白时返回 400")
    void parse_missingId_isRejected() {
        assertAll(
                () -> assertThatThrownBy(() -> ProductPageParams.parse(null))
                        .isInstanceOf(BadRequestException.class)
                        .hasMessage("商品 id 不能为空"),
                () -> assertThatThrownBy(() -> ProductPageParams.parse(""))
                        .isInstanceOf(BadRequestException.class)
                        .hasMessage("商品 id 不能为空"),
                () -> assertThatThrownBy(() -> ProductPageParams.parse("   "))
                        .isInstanceOf(BadRequestException.class)
                        .hasMessage("商品 id 不能为空"),
                () -> assertThatThrownBy(() -> ProductPageParams.parse("\t\n"))
                        .isInstanceOf(BadRequestException.class)
                        .hasMessage("商品 id 不能为空"));
    }

    @Test
    @DisplayName("id 非整数时返回 400")
    void parse_nonNumericId_isRejected() {
        assertAll(
                () -> assertThatThrownBy(() -> ProductPageParams.parse("abc"))
                        .isInstanceOf(BadRequestException.class)
                        .hasMessage("商品 id 格式非法"),
                () -> assertThatThrownBy(() -> ProductPageParams.parse("1.5"))
                        .isInstanceOf(BadRequestException.class),
                () -> assertThatThrownBy(() -> ProductPageParams.parse("12a"))
                        .isInstanceOf(BadRequestException.class));
    }

    @Test
    @DisplayName("id 为 0 或负数时返回 400")
    void parse_nonPositiveId_isRejected() {
        assertAll(
                () -> assertThatThrownBy(() -> ProductPageParams.parse("0"))
                        .isInstanceOf(BadRequestException.class)
                        .hasMessage("商品 id 格式非法"),
                () -> assertThatThrownBy(() -> ProductPageParams.parse("-3"))
                        .isInstanceOf(BadRequestException.class),
                () -> assertThatThrownBy(() -> ProductPageParams.parse(Long.toString(Long.MIN_VALUE)))
                        .isInstanceOf(BadRequestException.class));
    }

    @Test
    @DisplayName("id 超出 Long 范围时返回 400")
    void parse_overflowId_isRejected() {
        assertAll(
                () -> assertThatThrownBy(() -> ProductPageParams.parse("9223372036854775808"))
                        .isInstanceOf(BadRequestException.class)
                        .hasMessage("商品 id 格式非法"),
                () -> assertThatThrownBy(() -> ProductPageParams.parse("99999999999999999999"))
                        .isInstanceOf(BadRequestException.class));
    }
}
