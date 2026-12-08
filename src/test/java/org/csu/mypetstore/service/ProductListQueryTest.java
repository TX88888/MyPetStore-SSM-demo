package org.csu.mypetstore.service;

import org.csu.mypetstore.dto.CategoryCatalog;
import org.csu.mypetstore.dto.CategoryPageParams;
import org.csu.mypetstore.dto.ProductCard;
import org.csu.mypetstore.dto.ProductListPage;
import org.csu.mypetstore.entity.Category;
import org.csu.mypetstore.entity.Product;
import org.csu.mypetstore.enums.ProductSort;
import org.csu.mypetstore.enums.ProductType;
import org.csu.mypetstore.mapper.CategoryMapper;
import org.csu.mypetstore.mapper.ProductMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * ProductService#getCategoryProducts 真实数据库集成测试：使用 dev 配置只读已有教学数据。
 * 期望值全部由 ProductMapper、CategoryMapper 读出的原始数据在 Java 中独立计算，
 * 不写死库中当前条数，也不重置数据库；每次运行都以库中实际数据为基准。
 */
@SpringBootTest
@ActiveProfiles({"dev", "local"})
class ProductListQueryTest {

    private static final String ON_SALE = "ON_SALE";
    private static final int PAGE_SIZE = 6;
    private static final int MAX_PAGE_SIZE = CategoryPageParams.MAX_PAGE_SIZE;

    @Autowired
    private ProductService productService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private ProductMapper productMapper;

    @Autowired
    private CategoryMapper categoryMapper;

    private List<Product> onSaleProducts() {
        return productMapper.selectList(null).stream()
                .filter(p -> ON_SALE.equals(p.getStatus()))
                .toList();
    }

    /** 走真实链路：先由分类目录解析选型，再查列表。 */
    private ProductListPage query(Long categoryId,
                                  ProductType productType,
                                  String keyword,
                                  ProductSort sort,
                                  int page,
                                  int pageSize) {
        CategoryCatalog.Selection selection =
                categoryService.getCategoryCatalog().resolve(categoryId, productType);
        return productService.getCategoryProducts(selection,
                new CategoryPageParams(categoryId, productType, keyword, sort, page, pageSize));
    }

    private Category topCategory() {
        return categoryMapper.selectList(null).stream()
                .filter(c -> c.getParentId() == null)
                .findFirst()
                .orElseThrow(() -> new AssertionError("库中没有任何一级分类"));
    }

    /** 指定一级下的二级分类 id，独立于被测代码计算。 */
    private Set<Long> subCategoryIdsOf(Long topCategoryId) {
        return categoryMapper.selectList(null).stream()
                .filter(c -> topCategoryId.equals(c.getParentId()))
                .map(Category::getId)
                .collect(Collectors.toSet());
    }

    /** 编码后缀对应的二级分类 id，独立于被测代码计算。 */
    private Set<Long> subCategoryIdsBySuffix(String suffix) {
        return categoryMapper.selectList(null).stream()
                .filter(c -> c.getParentId() != null && c.getCode() != null && c.getCode().endsWith(suffix))
                .map(Category::getId)
                .collect(Collectors.toSet());
    }

    private static Comparator<Product> comparatorOf(ProductSort sort) {
        return switch (sort) {
            case PRICE_ASC -> Comparator.comparing(Product::getPrice)
                    .thenComparing(Product::getId);
            case PRICE_DESC -> Comparator.comparing(Product::getPrice).reversed()
                    .thenComparing(Product::getId);
            case NEWEST -> Comparator.comparing(Product::getCreatedAt).reversed()
                    .thenComparing(Comparator.comparing(Product::getId).reversed());
            case DEFAULT -> Comparator.comparing(Product::getSortOrder)
                    .thenComparing(Product::getId);
        };
    }

    /** 按分类范围、关键词、排序方式过滤排序后的完整 id 序列。 */
    private static List<Long> expectedSortedIds(List<Product> source,
                                                Set<Long> categoryIds,
                                                String keyword,
                                                ProductSort sort) {
        return source.stream()
                .filter(p -> categoryIds == null || categoryIds.contains(p.getCategoryId()))
                .filter(p -> keyword == null || (p.getName() != null && p.getName().contains(keyword)))
                .sorted(comparatorOf(sort))
                .map(Product::getId)
                .toList();
    }

    private static List<Long> idsOf(List<ProductCard> items) {
        return items.stream().map(ProductCard::id).toList();
    }

    @Test
    @DisplayName("无筛选时返回默认排序第一页：仅 ON_SALE，按 sort_order、id 升序，每页 6 条")
    void firstPageWithoutFilter_usesDefaultSortAndPageSize() {
        List<Product> all = onSaleProducts();
        assertThat(all).hasSizeGreaterThan(PAGE_SIZE);

        ProductListPage page = query(null, ProductType.ALL, null, ProductSort.DEFAULT, 1, PAGE_SIZE);
        List<Long> expected = expectedSortedIds(all, null, null, ProductSort.DEFAULT)
                .subList(0, PAGE_SIZE);

        assertThat(page.page()).isEqualTo(1);
        assertThat(page.pageSize()).isEqualTo(PAGE_SIZE);
        assertThat(page.total()).isEqualTo(all.size());
        assertThat(page.totalPages()).isEqualTo((all.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        assertThat(page.hasPrevious()).isFalse();
        assertThat(page.hasNext()).isTrue();
        assertThat(idsOf(page.items())).containsExactlyElementsOf(expected);
    }

    @Test
    @DisplayName("第二页接着第一页返回，hasPrevious 为 true")
    void secondPage_continuesAfterFirstPage() {
        List<Product> all = onSaleProducts();
        assertThat(all).hasSizeGreaterThan(PAGE_SIZE * 2);

        ProductListPage page = query(null, ProductType.ALL, null, ProductSort.DEFAULT, 2, PAGE_SIZE);
        List<Long> expected = expectedSortedIds(all, null, null, ProductSort.DEFAULT)
                .subList(PAGE_SIZE, PAGE_SIZE * 2);

        assertThat(page.hasPrevious()).isTrue();
        assertThat(idsOf(page.items())).containsExactlyElementsOf(expected);
    }

    @Test
    @DisplayName("按一级分类过滤：范围限定在该一级的全部二级分类内，标题取一级名称")
    void filtersByTopCategory() {
        List<Product> all = onSaleProducts();
        Category top = topCategory();
        Set<Long> expectedCategoryIds = subCategoryIdsOf(top.getId());
        assertThat(expectedCategoryIds).isNotEmpty();

        ProductListPage page = query(top.getId(), ProductType.ALL, null, ProductSort.DEFAULT, 1, MAX_PAGE_SIZE);
        List<Long> expected = expectedSortedIds(all, expectedCategoryIds, null, ProductSort.DEFAULT);
        assertThat(expected).isNotEmpty().hasSizeLessThan(all.size());

        assertThat(page.categoryId()).isEqualTo(top.getId());
        assertThat(page.productType()).isEqualTo(ProductType.ALL);
        assertThat(page.total()).isEqualTo(expected.size());
        assertThat(idsOf(page.items())).containsExactlyElementsOf(expected);
    }

    @Test
    @DisplayName("按二级分类过滤：只返回该二级的商品，并归一到一级、由 code 推断类型")
    void filtersBySubCategory_andResolvesToTopCategory() {
        List<Product> all = onSaleProducts();
        Category sub = categoryMapper.selectList(null).stream()
                .filter(c -> c.getParentId() != null)
                .findFirst()
                .orElseThrow(() -> new AssertionError("库中没有任何二级分类"));

        ProductListPage page = query(sub.getId(), ProductType.ALL, null, ProductSort.DEFAULT, 1, MAX_PAGE_SIZE);
        List<Long> expected = expectedSortedIds(all, Set.of(sub.getId()), null, ProductSort.DEFAULT);
        assertThat(expected).isNotEmpty();

        assertThat(page.categoryId()).isEqualTo(sub.getParentId());
        assertThat(page.productType()).isEqualTo(
                sub.getCode().endsWith("_PETS") ? ProductType.PETS : ProductType.SUPPLIES);
        assertThat(idsOf(page.items())).containsExactlyElementsOf(expected);
    }

    @Test
    @DisplayName("productType 跨五个一级生效：PETS 与 SUPPLIES 的并集等于全部上架商品")
    void filtersByProductTypeAcrossAllTopCategories() {
        List<Product> all = onSaleProducts();
        Set<Long> petsIds = subCategoryIdsBySuffix("_PETS");
        Set<Long> suppliesIds = subCategoryIdsBySuffix("_SUPPLIES");
        assertThat(petsIds).isNotEmpty();
        assertThat(suppliesIds).isNotEmpty();

        List<Long> expectedPets = expectedSortedIds(all, petsIds, null, ProductSort.DEFAULT);
        ProductListPage petsPage = query(null, ProductType.PETS, null, ProductSort.DEFAULT, 1, MAX_PAGE_SIZE);

        assertThat(expectedPets).isNotEmpty().hasSizeLessThan(all.size());
        assertThat(petsPage.productType()).isEqualTo(ProductType.PETS);
        assertThat(petsPage.total()).isEqualTo(expectedPets.size());
        assertThat(idsOf(petsPage.items())).containsExactlyElementsOf(expectedPets);

        // 两种类型的商品集合不重叠，合起来覆盖全部上架商品
        List<Long> expectedSupplies = expectedSortedIds(all, suppliesIds, null, ProductSort.DEFAULT);
        assertThat(expectedPets.size() + expectedSupplies.size()).isEqualTo(all.size());
    }

    @Test
    @DisplayName("关键词按 name 包含匹配，不匹配 sku，结果与 Java 独立计算一致")
    void keywordMatchesNameContaining() {
        List<Product> all = onSaleProducts();
        String keyword = "犬";

        List<Long> expected = expectedSortedIds(all, null, keyword, ProductSort.DEFAULT);
        assertThat(expected).isNotEmpty().hasSizeLessThan(all.size());

        ProductListPage page = query(null, ProductType.ALL, keyword, ProductSort.DEFAULT, 1, MAX_PAGE_SIZE);

        assertThat(page.keyword()).isEqualTo(keyword);
        assertThat(page.total()).isEqualTo(expected.size());
        assertThat(idsOf(page.items())).containsExactlyElementsOf(expected);
    }

    @Test
    @DisplayName("关键词中的 % 按字面量处理，不会退化成匹配全部")
    void keywordTreatsPercentAsLiteral() {
        assertKeywordIsLiteral("%");
    }

    @Test
    @DisplayName("关键词中的 _ 按字面量处理，不会退化成匹配单个字符")
    void keywordTreatsUnderscoreAsLiteral() {
        assertKeywordIsLiteral("_");
    }

    private void assertKeywordIsLiteral(String keyword) {
        List<Product> all = onSaleProducts();
        long literalMatches = all.stream()
                .filter(p -> p.getName() != null && p.getName().contains(keyword))
                .count();

        ProductListPage page = query(null, ProductType.ALL, keyword, ProductSort.DEFAULT, 1, MAX_PAGE_SIZE);

        // 未转义时 % 与 _ 会作为通配符匹配全部上架商品，此断言可区分转义是否生效
        assertThat(page.total()).isEqualTo(literalMatches);
        assertThat(page.total()).isNotEqualTo(all.size());
        assertThat(page.items()).hasSize((int) literalMatches);
    }

    @Test
    @DisplayName("四种排序方式各自生效，顺序与 Java 独立计算一致")
    void sortsFollowWhitelist() {
        List<Product> all = onSaleProducts();
        assertThat(all).hasSizeGreaterThan(MAX_PAGE_SIZE);

        for (ProductSort sort : ProductSort.values()) {
            ProductListPage page = query(null, ProductType.ALL, null, sort, 1, MAX_PAGE_SIZE);
            List<Long> expected = expectedSortedIds(all, null, null, sort)
                    .subList(0, MAX_PAGE_SIZE);

            assertThat(page.sort()).isEqualTo(sort);
            assertThat(idsOf(page.items()))
                    .as("排序方式 %s", sort)
                    .containsExactlyElementsOf(expected);
        }
    }

    @Test
    @DisplayName("页码超过末页时返回空列表，total 与 totalPages 仍为真实值")
    void pageBeyondLastPage_returnsEmptyItemsWithCorrectTotal() {
        List<Product> all = onSaleProducts();
        int beyondLast = (all.size() + PAGE_SIZE - 1) / PAGE_SIZE + 5;

        ProductListPage page = query(null, ProductType.ALL, null, ProductSort.DEFAULT, beyondLast, PAGE_SIZE);

        assertThat(page.page()).isEqualTo(beyondLast);
        assertThat(page.items()).isEmpty();
        assertThat(page.total()).isEqualTo(all.size());
        assertThat(page.totalPages()).isEqualTo((all.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        assertThat(page.hasPrevious()).isTrue();
        assertThat(page.hasNext()).isFalse();
    }

    @Test
    @DisplayName("二级分类 id 列表为空时直接返回空页：total 为 0，不退化成查全部")
    void emptyCategoryIds_returnsEmptyPageInsteadOfAllProducts() {
        List<Product> all = onSaleProducts();
        CategoryCatalog.Selection emptySelection =
                new CategoryCatalog.Selection(1L, "犬类", ProductType.ALL, List.of(), null);

        ProductListPage page = productService.getCategoryProducts(emptySelection,
                new CategoryPageParams(1L, ProductType.ALL, null, ProductSort.DEFAULT, 1, PAGE_SIZE));

        // 若下发 IN () 会触发 SQL 语法错误，此处能正常返回即证明未生成空 IN 条件
        assertThat(page.items()).isEmpty();
        assertThat(page.total()).isZero();
        assertThat(page.totalPages()).isZero();
        assertThat(page.hasPrevious()).isFalse();
        assertThat(page.hasNext()).isFalse();
        assertThat(page.total()).isNotEqualTo(all.size());
    }

    @Test
    @DisplayName("零库存商品仍出现在列表中，soldOut 标记与 stock 一致")
    void zeroStockProductsRemainInList() {
        List<Product> all = onSaleProducts();
        List<Product> zeroStock = all.stream()
                .filter(p -> p.getStock() != null && p.getStock() == 0)
                .toList();
        assertThat(zeroStock).isNotEmpty();

        Product sample = zeroStock.getFirst();
        ProductListPage page = query(sample.getCategoryId(), ProductType.ALL, null,
                ProductSort.DEFAULT, 1, MAX_PAGE_SIZE);

        List<Long> expectedZeroIds = zeroStock.stream()
                .filter(p -> sample.getCategoryId().equals(p.getCategoryId()))
                .map(Product::getId)
                .toList();
        assertThat(idsOf(page.items())).containsAll(expectedZeroIds);

        ProductCard card = page.items().stream()
                .filter(c -> c.id().equals(sample.getId()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("零库存商品未出现在列表中"));
        assertThat(card.stock()).isZero();
        assertThat(card.soldOut()).isTrue();

        assertThat(page.items()).allMatch(c -> c.soldOut() == (c.stock() == 0));
        assertThat(page.total()).isGreaterThan(expectedZeroIds.size());
    }
}
