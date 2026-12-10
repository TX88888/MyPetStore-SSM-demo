package org.csu.mypetstore.service;

import org.csu.mypetstore.dto.CategoryCatalog;
import org.csu.mypetstore.dto.CategoryPath;
import org.csu.mypetstore.dto.ProductDetail;
import org.csu.mypetstore.entity.Product;
import org.csu.mypetstore.entity.ProductImage;
import org.csu.mypetstore.exception.NotFoundException;
import org.csu.mypetstore.mapper.ProductImageMapper;
import org.csu.mypetstore.mapper.ProductMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * ProductService#getProductDetail 的纯单元测试：Mockito 模拟 Mapper 与 CategoryService，
 * 覆盖不存在/下架/分类缺失/相册回退/库存边界与只读约束，不连接数据库。
 */
@ExtendWith(MockitoExtension.class)
class ProductDetailUnitTest {

    @Mock
    private ProductMapper productMapper;

    @Mock
    private ProductImageMapper productImageMapper;

    @Mock
    private CategoryService categoryService;

    @InjectMocks
    private ProductService productService;

    private static Product product(long id) {
        Product product = new Product();
        product.setId(id);
        product.setSku("K9-BGL-03");
        product.setCategoryId(101L);
        product.setName("比格犬");
        product.setSummary("详情页单测教学商品。");
        product.setDescription("详情第一行\n详情第二行");
        product.setCoverImage("images/products/K9-BGL-03/1.jpg");
        product.setPrice(new BigDecimal("1280.00"));
        product.setStock(10);
        product.setStatus("ON_SALE");
        return product;
    }

    private static CategoryCatalog catalog() {
        return new CategoryCatalog(List.of(
                new CategoryCatalog.TopCategory(1L, "DOGS", "犬类", List.of(
                        new CategoryCatalog.SubCategory(101L, "DOGS_PETS", "宠物"),
                        new CategoryCatalog.SubCategory(102L, "DOGS_SUPPLIES", "用品")))));
    }

    private static ProductImage image(long id, String path, String altText, int sortOrder) {
        ProductImage image = new ProductImage();
        image.setId(id);
        image.setProductId(1L);
        image.setImagePath(path);
        image.setAltText(altText);
        image.setSortOrder(sortOrder);
        return image;
    }

    @Test
    @DisplayName("商品不存在：抛 NotFoundException，不再查分类与相册")
    void detail_missingProduct_throwsNotFound() {
        when(productMapper.selectById(999L)).thenReturn(null);

        assertThatThrownBy(() -> productService.getProductDetail(999L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("商品不存在或已下架");

        verifyNoInteractions(categoryService, productImageMapper);
    }

    @Test
    @DisplayName("商品已下架：抛 NotFoundException，不加载分类与相册")
    void detail_draftProduct_throwsNotFound() {
        Product draft = product(12L);
        draft.setStatus("DRAFT");
        when(productMapper.selectById(12L)).thenReturn(draft);

        assertThatThrownBy(() -> productService.getProductDetail(12L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("商品不存在或已下架");

        verifyNoInteractions(categoryService, productImageMapper);
    }

    @Test
    @DisplayName("上架商品：字段、分类路径与相册映射正确")
    void detail_onSaleProduct_mapsFieldsCategoryPathAndAlbum() {
        when(productMapper.selectById(1L)).thenReturn(product(1L));
        when(categoryService.getCategoryCatalog()).thenReturn(catalog());
        when(productImageMapper.selectList(any())).thenReturn(List.of(
                image(1L, "images/products/K9-BGL-03/1.jpg", "教学展示图1", 10),
                image(2L, "images/products/K9-BGL-03/2.jpg", "教学展示图2", 20)));

        ProductDetail detail = productService.getProductDetail(1L);

        assertThat(detail.id()).isEqualTo(1L);
        assertThat(detail.sku()).isEqualTo("K9-BGL-03");
        assertThat(detail.name()).isEqualTo("比格犬");
        assertThat(detail.summary()).isEqualTo("详情页单测教学商品。");
        assertThat(detail.description()).isEqualTo("详情第一行\n详情第二行");
        assertThat(detail.coverImage()).isEqualTo("images/products/K9-BGL-03/1.jpg");
        assertThat(detail.price()).isEqualByComparingTo(new BigDecimal("1280.00"));
        assertThat(detail.stock()).isEqualTo(10);
        assertThat(detail.soldOut()).isFalse();
        assertThat(detail.categoryPath()).isEqualTo(new CategoryPath(1L, "犬类", 101L, "宠物"));
        assertThat(detail.images()).containsExactly(
                new ProductDetail.Image("images/products/K9-BGL-03/1.jpg", "教学展示图1"),
                new ProductDetail.Image("images/products/K9-BGL-03/2.jpg", "教学展示图2"));
    }

    @Test
    @DisplayName("商品分类在目录中缺失：抛“商品分类不可用”，不再查相册")
    void detail_categoryMissing_throwsNotFound() {
        Product product = product(1L);
        product.setCategoryId(999L);
        when(productMapper.selectById(1L)).thenReturn(product);
        when(categoryService.getCategoryCatalog()).thenReturn(catalog());

        assertThatThrownBy(() -> productService.getProductDetail(1L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("商品分类不可用");

        verify(productImageMapper, never()).selectList(any());
    }

    @Test
    @DisplayName("无相册时回退封面，alt 使用商品名称")
    void detail_albumEmpty_fallsBackToCover() {
        when(productMapper.selectById(1L)).thenReturn(product(1L));
        when(categoryService.getCategoryCatalog()).thenReturn(catalog());
        when(productImageMapper.selectList(any())).thenReturn(List.of());

        ProductDetail detail = productService.getProductDetail(1L);

        assertThat(detail.images()).containsExactly(
                new ProductDetail.Image("images/products/K9-BGL-03/1.jpg", "比格犬"));
    }

    @Test
    @DisplayName("无相册且封面空白：返回空相册，交由模板兜底")
    void detail_albumEmptyAndBlankCover_returnsEmptyImages() {
        Product product = product(1L);
        product.setCoverImage("   ");
        when(productMapper.selectById(1L)).thenReturn(product);
        when(categoryService.getCategoryCatalog()).thenReturn(catalog());
        when(productImageMapper.selectList(any())).thenReturn(List.of());

        assertThat(productService.getProductDetail(1L).images()).isEmpty();
    }

    @Test
    @DisplayName("零库存：soldOut 为 true")
    void detail_zeroStock_marksSoldOut() {
        Product product = product(8L);
        product.setStock(0);
        when(productMapper.selectById(8L)).thenReturn(product);
        when(categoryService.getCategoryCatalog()).thenReturn(catalog());
        when(productImageMapper.selectList(any())).thenReturn(List.of());

        ProductDetail detail = productService.getProductDetail(8L);

        assertThat(detail.stock()).isZero();
        assertThat(detail.soldOut()).isTrue();
    }

    @Test
    @DisplayName("库存为 null：按 0 处理并标记售罄")
    void detail_nullStock_treatedAsZeroAndSoldOut() {
        Product product = product(9L);
        product.setStock(null);
        when(productMapper.selectById(9L)).thenReturn(product);
        when(categoryService.getCategoryCatalog()).thenReturn(catalog());
        when(productImageMapper.selectList(any())).thenReturn(List.of());

        ProductDetail detail = productService.getProductDetail(9L);

        assertThat(detail.stock()).isZero();
        assertThat(detail.soldOut()).isTrue();
    }

    @Test
    @DisplayName("只读：不调用任何商品写操作")
    void detail_neverWritesProduct() {
        when(productMapper.selectById(1L)).thenReturn(product(1L));
        when(categoryService.getCategoryCatalog()).thenReturn(catalog());
        when(productImageMapper.selectList(any())).thenReturn(List.of());

        productService.getProductDetail(1L);

        verify(productMapper, never()).insert(any(Product.class));
        verify(productMapper, never()).updateById(any(Product.class));
        verify(productMapper, never()).update(any(Product.class), any());
    }
}
