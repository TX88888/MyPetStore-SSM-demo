package org.csu.mypetstore.mapper;

import org.csu.mypetstore.entity.Product;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * ProductMapper 真实数据库集成测试：使用 dev 配置只读已有教学数据（id=1 商品），
 * 直接调用 BaseMapper.selectById，验证 BigDecimal 价格、库存、状态、版本、时间与下划线字段映射。
 */
@SpringBootTest
@ActiveProfiles({"dev", "local"})
class ProductMapperTest {

    @Autowired
    private ProductMapper productMapper;

    @Test
    @DisplayName("selectById 读取商品：BigDecimal 价格、库存、状态与时间映射正确（只读教学数据 id=1）")
    void selectById_product_mapsFields() {
        Product product = productMapper.selectById(1L);

        assertThat(product).isNotNull();
        assertThat(product.getId()).isEqualTo(1L);
        assertThat(product.getSku()).isEqualTo("K9-BGL-03");
        assertThat(product.getCategoryId()).isEqualTo(101L);
        assertThat(product.getName()).isEqualTo("比格犬");

        // DECIMAL(12,2) 映射为 BigDecimal，按值比较（忽略标度差异）
        assertThat(product.getPrice()).isInstanceOf(BigDecimal.class);
        assertThat(product.getPrice()).isEqualByComparingTo(new BigDecimal("1280.00"));

        // INT 库存、状态、排序、BIGINT 版本
        assertThat(product.getStock()).isEqualTo(10);
        assertThat(product.getStatus()).isEqualTo("ON_SALE");
        assertThat(product.getSortOrder()).isEqualTo(10);
        assertThat(product.getVersion()).isEqualTo(0L);
        assertThat(product.getCoverImage()).isEqualTo("images/products/K9-BGL-03/1.jpg");

        // DATETIME 映射为 LocalDateTime
        assertThat(product.getCreatedAt()).isNotNull();
        assertThat(product.getUpdatedAt()).isNotNull();
    }
}
