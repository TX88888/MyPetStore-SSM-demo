package org.csu.mypetstore.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.csu.mypetstore.entity.Product;
import org.csu.mypetstore.entity.ProductImage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * ProductImageMapper 真实数据库集成测试：使用 dev 配置只读已有教学数据，
 * 直接调用 BaseMapper.selectList，验证下划线字段映射与相册按 sort_order、id 升序。
 */
@SpringBootTest
@ActiveProfiles({"dev", "local"})
class ProductImageMapperTest {

    @Autowired
    private ProductImageMapper productImageMapper;

    @Autowired
    private ProductMapper productMapper;

    /** 相册查询条件只按商品过滤，排序由调用方指定，与后续 Service 的展示顺序一致。 */
    private List<ProductImage> albumOf(Long productId) {
        return productImageMapper.selectList(new LambdaQueryWrapper<ProductImage>()
                .eq(ProductImage::getProductId, productId)
                .orderByAsc(ProductImage::getSortOrder, ProductImage::getId));
    }

    @Test
    @DisplayName("selectList 读取商品相册：字段映射正确，按 sort_order、id 升序（只读教学数据 product_id=1）")
    void selectList_productAlbum_mapsFieldsInSortOrder() {
        List<ProductImage> images = albumOf(1L);

        assertThat(images).hasSize(4);
        assertThat(images).extracting(ProductImage::getSortOrder).containsExactly(10, 20, 30, 40);
        assertThat(images).extracting(ProductImage::getId).containsExactly(1L, 2L, 3L, 4L);
        assertThat(images).allMatch(image -> image.getProductId().equals(1L));

        // 逐字段验证下划线列到驼峰属性的映射
        ProductImage cover = images.getFirst();
        assertThat(cover.getId()).isEqualTo(1L);
        assertThat(cover.getProductId()).isEqualTo(1L);
        assertThat(cover.getImagePath()).isEqualTo("images/products/K9-BGL-03/1.jpg");
        assertThat(cover.getAltText()).isEqualTo("比格犬·教学展示图1");
    }

    @Test
    @DisplayName("无相册商品返回空列表：DOG-LEASH-26 未预置相册（只读教学数据）")
    void selectList_productWithoutAlbum_returnsEmptyList() {
        Product product = productMapper.selectOne(new LambdaQueryWrapper<Product>()
                .eq(Product::getSku, "DOG-LEASH-26"));
        assertThat(product).as("库中缺少 DOG-LEASH-26 教学数据").isNotNull();

        assertThat(albumOf(product.getId())).isEmpty();
    }
}
