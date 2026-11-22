package org.csu.mypetstore.service;

import org.csu.mypetstore.entity.Product;
import org.csu.mypetstore.mapper.ProductMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Comparator;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * ProductService 真实数据库集成测试：使用 dev 配置只读已有教学数据。
 * 复用 ProductMapper 读取全部商品，在 Java 中独立计算过滤、排序与数量上限，
 * 再与 getNewProducts / getFeaturedProducts 的结果核对，不重置数据库、不模拟数据读取。
 */
@SpringBootTest
@ActiveProfiles({"dev", "local"})
class ProductServiceTest {

    private static final String ON_SALE = "ON_SALE";

    @Autowired
    private ProductService productService;

    @Autowired
    private ProductMapper productMapper;

    private List<Product> onSaleProducts() {
        return productMapper.selectList(null).stream()
                .filter(p -> ON_SALE.equals(p.getStatus()))
                .toList();
    }

    @Test
    @DisplayName("getNewProducts 仅含 ON_SALE，按 created_at、id 倒序，最多 3 项，与 Java 独立计算一致")
    void getNewProducts_filtersOnSaleOrdersByCreatedAtDescIdDesc_limit3() {
        List<Product> onSale = onSaleProducts();
        // 上架商品多于 3，确保 LIMIT 3 是真实截断而非数据本就不足
        assertThat(onSale).hasSizeGreaterThan(3);

        List<Long> expectedIds = onSale.stream()
                .sorted(Comparator.comparing(Product::getCreatedAt).reversed()
                        .thenComparing(Comparator.comparing(Product::getId).reversed()))
                .limit(3)
                .map(Product::getId)
                .toList();

        List<Product> actual = productService.getNewProducts();

        assertThat(actual).hasSize(expectedIds.size());
        assertThat(actual).allMatch(p -> ON_SALE.equals(p.getStatus()));
        assertThat(actual.stream().map(Product::getId).toList())
                .containsExactlyElementsOf(expectedIds);
    }

    @Test
    @DisplayName("getFeaturedProducts 仅含 ON_SALE，按 sort_order、id 升序，最多 4 项，与 Java 独立计算一致")
    void getFeaturedProducts_filtersOnSaleOrdersBySortAscIdAsc_limit4() {
        List<Product> onSale = onSaleProducts();
        // 上架商品多于 4，确保 LIMIT 4 是真实截断
        assertThat(onSale).hasSizeGreaterThan(4);

        List<Long> expectedIds = onSale.stream()
                .sorted(Comparator.comparing(Product::getSortOrder).thenComparing(Product::getId))
                .limit(4)
                .map(Product::getId)
                .toList();

        List<Product> actual = productService.getFeaturedProducts();

        assertThat(actual).hasSize(expectedIds.size());
        assertThat(actual).allMatch(p -> ON_SALE.equals(p.getStatus()));
        assertThat(actual.stream().map(Product::getId).toList())
                .containsExactlyElementsOf(expectedIds);
    }
}
