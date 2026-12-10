package org.csu.mypetstore.dto;

import org.csu.mypetstore.enums.ProductType;
import org.csu.mypetstore.exception.NotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * CategoryCatalog 选型解析单元测试：在内存中构造分类树，不启动 Spring、不连接数据库。
 * 覆盖 resolve 的全部分支：未传分类、命中一级、命中二级、一级下无匹配二级、
 * 编码后缀无法识别时兜底、分类 id 不存在。
 */
class CategoryCatalogTest {

    /**
     * 测试用分类树：犬类与猫类各有一个宠物和一个用品二级；
     * 水族没有任何二级，用于验证空范围；鸟类的二级编码后缀无法识别，用于验证兜底。
     */
    private static CategoryCatalog catalog() {
        return new CategoryCatalog(List.of(
                new CategoryCatalog.TopCategory(1L, "DOGS", "犬类", List.of(
                        new CategoryCatalog.SubCategory(101L, "DOGS_PETS", "宠物"),
                        new CategoryCatalog.SubCategory(102L, "DOGS_SUPPLIES", "用品"))),
                new CategoryCatalog.TopCategory(2L, "CATS", "猫类", List.of(
                        new CategoryCatalog.SubCategory(201L, "CATS_PETS", "宠物"),
                        new CategoryCatalog.SubCategory(202L, "CATS_SUPPLIES", "用品"))),
                new CategoryCatalog.TopCategory(3L, "FISH", "水族", List.of()),
                new CategoryCatalog.TopCategory(4L, "BIRDS", "鸟类", List.of(
                        new CategoryCatalog.SubCategory(401L, "BIRDS_OTHER", "其他")))));
    }

    @Test
    @DisplayName("未传分类且类型为全部时，不限定分类范围，标题为全部商品")
    void resolve_withoutCategoryAndAllType_doesNotRestrictCategory() {
        CategoryCatalog.Selection selection = catalog().resolve(null, ProductType.ALL);

        assertAll(
                () -> assertThat(selection.title()).isEqualTo("全部商品"),
                () -> assertThat(selection.topCategoryId()).isNull(),
                () -> assertThat(selection.productType()).isEqualTo(ProductType.ALL),
                () -> assertThat(selection.categoryIds()).isNull(),
                () -> assertThat(selection.redirectTopCategoryId()).isNull(),
                () -> assertThat(selection.needsRedirect()).isFalse());
    }

    @Test
    @DisplayName("未传分类且类型为宠物时，跨全部一级收集后缀为 _PETS 的二级分类")
    void resolve_withoutCategoryAndPetsType_collectsPetsAcrossTopCategories() {
        CategoryCatalog.Selection selection = catalog().resolve(null, ProductType.PETS);

        assertAll(
                () -> assertThat(selection.title()).isEqualTo("全部商品"),
                () -> assertThat(selection.topCategoryId()).isNull(),
                () -> assertThat(selection.productType()).isEqualTo(ProductType.PETS),
                () -> assertThat(selection.categoryIds()).containsExactly(101L, 201L),
                () -> assertThat(selection.needsRedirect()).isFalse());
    }

    @Test
    @DisplayName("未传分类且类型为用品时，跨全部一级收集后缀为 _SUPPLIES 的二级分类")
    void resolve_withoutCategoryAndSuppliesType_collectsSuppliesAcrossTopCategories() {
        CategoryCatalog.Selection selection = catalog().resolve(null, ProductType.SUPPLIES);

        assertThat(selection.categoryIds()).containsExactly(102L, 202L);
        assertThat(selection.productType()).isEqualTo(ProductType.SUPPLIES);
    }

    @Test
    @DisplayName("命中一级且类型为全部时，范围是该一级下全部二级，标题取一级名称")
    void resolve_topCategoryWithAllType_returnsAllChildren() {
        CategoryCatalog.Selection selection = catalog().resolve(1L, ProductType.ALL);

        assertAll(
                () -> assertThat(selection.title()).isEqualTo("犬类"),
                () -> assertThat(selection.topCategoryId()).isEqualTo(1L),
                () -> assertThat(selection.productType()).isEqualTo(ProductType.ALL),
                () -> assertThat(selection.categoryIds()).containsExactly(101L, 102L),
                () -> assertThat(selection.redirectTopCategoryId()).isNull(),
                () -> assertThat(selection.needsRedirect()).isFalse());
    }

    @Test
    @DisplayName("命中一级且限定类型时，只保留该一级下匹配后缀的二级")
    void resolve_topCategoryWithType_filtersChildrenBySuffix() {
        CategoryCatalog catalog = catalog();

        assertThat(catalog.resolve(1L, ProductType.PETS).categoryIds())
                .containsExactly(101L);
        assertThat(catalog.resolve(1L, ProductType.SUPPLIES).categoryIds())
                .containsExactly(102L);
    }

    @Test
    @DisplayName("一级下没有匹配类型的二级时返回空列表，不退化成整个一级")
    void resolve_topCategoryWithoutMatchingChild_returnsEmptyList() {
        CategoryCatalog.Selection selection = catalog().resolve(3L, ProductType.PETS);

        assertAll(
                () -> assertThat(selection.title()).isEqualTo("水族"),
                () -> assertThat(selection.topCategoryId()).isEqualTo(3L),
                () -> assertThat(selection.categoryIds()).isEmpty(),
                () -> assertThat(selection.needsRedirect()).isFalse());
    }

    @Test
    @DisplayName("命中二级时归一为所属一级，类型由 code 后缀推断，并标记需要重定向")
    void resolve_subCategory_normalizesToTopAndInfersType() {
        CategoryCatalog.Selection selection = catalog().resolve(101L, ProductType.ALL);

        assertAll(
                () -> assertThat(selection.title()).isEqualTo("犬类"),
                () -> assertThat(selection.topCategoryId()).isEqualTo(1L),
                () -> assertThat(selection.productType()).isEqualTo(ProductType.PETS),
                () -> assertThat(selection.categoryIds()).containsExactly(101L),
                () -> assertThat(selection.redirectTopCategoryId()).isEqualTo(1L),
                () -> assertThat(selection.needsRedirect()).isTrue());
    }

    @Test
    @DisplayName("命中二级且显式指定类型时以显式类型为准，但查询范围仍是命中的二级，需由重定向纠正")
    void resolve_subCategoryWithExplicitType_prefersExplicitType() {
        CategoryCatalog.Selection selection = catalog().resolve(101L, ProductType.SUPPLIES);

        assertAll(
                () -> assertThat(selection.productType()).isEqualTo(ProductType.SUPPLIES),
                () -> assertThat(selection.categoryIds()).containsExactly(101L),
                () -> assertThat(selection.redirectTopCategoryId()).isEqualTo(1L),
                () -> assertThat(selection.needsRedirect()).isTrue());
    }

    @Test
    @DisplayName("二级编码后缀无法识别时类型兜底为全部，页面仍可用")
    void resolve_unrecognizedSuffix_fallsBackToAllType() {
        CategoryCatalog.Selection selection = catalog().resolve(401L, ProductType.ALL);

        assertAll(
                () -> assertThat(selection.productType()).isEqualTo(ProductType.ALL),
                () -> assertThat(selection.categoryIds()).containsExactly(401L),
                () -> assertThat(selection.redirectTopCategoryId()).isEqualTo(4L));
    }

    @Test
    @DisplayName("分类 id 不存在时抛出分类不可用，不静默返回全部商品")
    void resolve_unknownCategoryId_throwsNotFound() {
        CategoryCatalog catalog = catalog();

        assertThatThrownBy(() -> catalog.resolve(9999L, ProductType.ALL))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("分类不可用");
        assertThatThrownBy(() -> catalog.resolve(0L, ProductType.ALL))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> catalog.resolve(-1L, ProductType.ALL))
                .isInstanceOf(NotFoundException.class);
    }
}
