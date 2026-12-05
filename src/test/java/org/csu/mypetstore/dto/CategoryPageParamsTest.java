package org.csu.mypetstore.dto;

import org.csu.mypetstore.enums.ProductSort;
import org.csu.mypetstore.enums.ProductType;
import org.csu.mypetstore.exception.BadRequestException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;

class CategoryPageParamsTest {

    private static CategoryPageParams withCategoryId(String categoryId) {
        return CategoryPageParams.parse(categoryId, null, null, null, null, null);
    }

    private static CategoryPageParams withProductType(String productType) {
        return CategoryPageParams.parse(null, productType, null, null, null, null);
    }

    private static CategoryPageParams withKeyword(String keyword) {
        return CategoryPageParams.parse(null, null, keyword, null, null, null);
    }

    private static CategoryPageParams withSort(String sort) {
        return CategoryPageParams.parse(null, null, null, sort, null, null);
    }

    private static CategoryPageParams withPage(String page) {
        return CategoryPageParams.parse(null, null, null, null, page, null);
    }

    private static CategoryPageParams withPageSize(String pageSize) {
        return CategoryPageParams.parse(null, null, null, null, null, pageSize);
    }

    private static void assertDefaults(CategoryPageParams params) {
        assertAll(
                () -> assertThat(params.categoryId()).isNull(),
                () -> assertThat(params.productType()).isEqualTo(ProductType.ALL),
                () -> assertThat(params.keyword()).isNull(),
                () -> assertThat(params.sort()).isEqualTo(ProductSort.DEFAULT),
                () -> assertThat(params.page()).isEqualTo(1),
                () -> assertThat(params.pageSize()).isEqualTo(CategoryPageParams.DEFAULT_PAGE_SIZE));
    }

    @Test
    @DisplayName("六个参数全未传时使用默认值")
    void parse_allMissing_usesDefaults() {
        assertDefaults(CategoryPageParams.parse(null, null, null, null, null, null));
    }

    @Test
    @DisplayName("空白字符串等价于未传")
    void parse_blankValues_useDefaults() {
        assertDefaults(CategoryPageParams.parse(" ", "", "   ", "", "", ""));
    }

    @Test
    @DisplayName("合法参数按原值保留")
    void parse_validValues_arePreserved() {
        CategoryPageParams params =
                CategoryPageParams.parse("1", "PETS", "金毛", "PRICE_ASC", "2", "12");

        assertAll(
                () -> assertThat(params.categoryId()).isEqualTo(1L),
                () -> assertThat(params.productType()).isEqualTo(ProductType.PETS),
                () -> assertThat(params.keyword()).isEqualTo("金毛"),
                () -> assertThat(params.sort()).isEqualTo(ProductSort.PRICE_ASC),
                () -> assertThat(params.page()).isEqualTo(2),
                () -> assertThat(params.pageSize()).isEqualTo(12));
    }

    @Test
    @DisplayName("接受全部三个商品类型值")
    void parse_acceptsAllProductTypes() {
        assertAll(
                () -> assertThat(withProductType("ALL").productType()).isEqualTo(ProductType.ALL),
                () -> assertThat(withProductType("PETS").productType()).isEqualTo(ProductType.PETS),
                () -> assertThat(withProductType("SUPPLIES").productType()).isEqualTo(ProductType.SUPPLIES));
    }

    @Test
    @DisplayName("接受全部四个排序值")
    void parse_acceptsAllSortValues() {
        assertAll(
                () -> assertThat(withSort("DEFAULT").sort()).isEqualTo(ProductSort.DEFAULT),
                () -> assertThat(withSort("PRICE_ASC").sort()).isEqualTo(ProductSort.PRICE_ASC),
                () -> assertThat(withSort("PRICE_DESC").sort()).isEqualTo(ProductSort.PRICE_DESC),
                () -> assertThat(withSort("NEWEST").sort()).isEqualTo(ProductSort.NEWEST));
    }

    @Test
    @DisplayName("关键字去除首尾空白，保留内部空格")
    void parse_keyword_isStripped() {
        assertAll(
                () -> assertThat(withKeyword("  金毛寻回犬  ").keyword()).isEqualTo("金毛寻回犬"),
                () -> assertThat(withKeyword(" 金 毛 ").keyword()).isEqualTo("金 毛"),
                () -> assertThat(withKeyword("\t\n ").keyword()).isNull());
    }

    @Test
    @DisplayName("页码小于 1 时归一为 1")
    void parse_pageBelowOne_normalizesToOne() {
        assertAll(
                () -> assertThat(withPage("0").page()).isEqualTo(1),
                () -> assertThat(withPage("-7").page()).isEqualTo(1));
    }

    @Test
    @DisplayName("页大小边界 1 和 50 被接受")
    void parse_pageSizeBoundaries_areAccepted() {
        assertAll(
                () -> assertThat(withPageSize("1").pageSize()).isEqualTo(1),
                () -> assertThat(withPageSize("50").pageSize()).isEqualTo(50));
    }

    @Test
    @DisplayName("关键字恰好 120 字符被接受")
    void parse_keywordAtMaxLength_isAccepted() {
        String keyword = "宠".repeat(CategoryPageParams.MAX_KEYWORD_LENGTH);

        assertThat(withKeyword(keyword).keyword()).hasSize(CategoryPageParams.MAX_KEYWORD_LENGTH);
    }

    @Test
    @DisplayName("分类 ID 非整数、非正数或溢出时返回 400")
    void parse_invalidCategoryId_isRejected() {
        assertAll(
                () -> assertThatThrownBy(() -> withCategoryId("abc"))
                        .isInstanceOf(BadRequestException.class)
                        .hasMessageContaining("categoryId"),
                () -> assertThatThrownBy(() -> withCategoryId("1.5"))
                        .isInstanceOf(BadRequestException.class),
                () -> assertThatThrownBy(() -> withCategoryId("0"))
                        .isInstanceOf(BadRequestException.class),
                () -> assertThatThrownBy(() -> withCategoryId("-3"))
                        .isInstanceOf(BadRequestException.class),
                () -> assertThatThrownBy(() -> withCategoryId("99999999999999999999"))
                        .isInstanceOf(BadRequestException.class));
    }

    @Test
    @DisplayName("商品类型不在白名单时返回 400")
    void parse_unknownProductType_isRejected() {
        assertAll(
                () -> assertThatThrownBy(() -> withProductType("pets"))
                        .isInstanceOf(BadRequestException.class)
                        .hasMessageContaining("productType"),
                () -> assertThatThrownBy(() -> withProductType("FOO"))
                        .isInstanceOf(BadRequestException.class),
                () -> assertThatThrownBy(() -> withProductType("全部"))
                        .isInstanceOf(BadRequestException.class));
    }

    @Test
    @DisplayName("排序值不在白名单时返回 400")
    void parse_unknownSort_isRejected() {
        assertAll(
                () -> assertThatThrownBy(() -> withSort("price_asc"))
                        .isInstanceOf(BadRequestException.class)
                        .hasMessageContaining("sort"),
                () -> assertThatThrownBy(() -> withSort("POPULAR"))
                        .isInstanceOf(BadRequestException.class),
                () -> assertThatThrownBy(() -> withSort("销量")).isInstanceOf(BadRequestException.class));
    }

    @Test
    @DisplayName("页码非整数或溢出时返回 400")
    void parse_invalidPage_isRejected() {
        assertAll(
                () -> assertThatThrownBy(() -> withPage("abc"))
                        .isInstanceOf(BadRequestException.class)
                        .hasMessageContaining("page"),
                () -> assertThatThrownBy(() -> withPage("1.5"))
                        .isInstanceOf(BadRequestException.class),
                () -> assertThatThrownBy(() -> withPage("2147483648"))
                        .isInstanceOf(BadRequestException.class));
    }

    @Test
    @DisplayName("页大小越界或格式错误时返回 400")
    void parse_invalidPageSize_isRejected() {
        assertAll(
                () -> assertThatThrownBy(() -> withPageSize("0"))
                        .isInstanceOf(BadRequestException.class)
                        .hasMessageContaining("pageSize"),
                () -> assertThatThrownBy(() -> withPageSize("51"))
                        .isInstanceOf(BadRequestException.class),
                () -> assertThatThrownBy(() -> withPageSize("-1"))
                        .isInstanceOf(BadRequestException.class),
                () -> assertThatThrownBy(() -> withPageSize("abc"))
                        .isInstanceOf(BadRequestException.class),
                () -> assertThatThrownBy(() -> withPageSize("6.0"))
                        .isInstanceOf(BadRequestException.class));
    }

    @Test
    @DisplayName("关键字超过 120 字符时返回 400")
    void parse_keywordTooLong_isRejected() {
        String keyword = "宠".repeat(CategoryPageParams.MAX_KEYWORD_LENGTH + 1);

        assertThatThrownBy(() -> withKeyword(keyword))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("keyword");
    }
}
