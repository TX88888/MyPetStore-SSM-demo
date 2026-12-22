package org.csu.mypetstore.controller;

import org.csu.mypetstore.dto.CategoryCatalog;
import org.csu.mypetstore.dto.CategoryNavigation;
import org.csu.mypetstore.dto.CategoryPageParams;
import org.csu.mypetstore.dto.CategoryPath;
import org.csu.mypetstore.dto.ProductDetail;
import org.csu.mypetstore.dto.ProductListPage;
import org.csu.mypetstore.entity.Product;
import org.csu.mypetstore.enums.ProductSort;
import org.csu.mypetstore.enums.ProductType;
import org.csu.mypetstore.exception.NotFoundException;
import org.csu.mypetstore.service.CategoryService;
import org.csu.mypetstore.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.View;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * ProductController 纯单元测试：Mockito 模拟 Service，MockMvc 只验证路由、
 * 状态码、视图名与 Model，不启动 Spring、不渲染模板、不连数据库。
 */
@ExtendWith(MockitoExtension.class)
class ProductControllerTest {

    @Mock
    private CategoryService categoryService;

    @Mock
    private ProductService productService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ProductController controller = new ProductController(categoryService, productService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new PageExceptionHandler())
                .setViewResolvers(noOpViewResolver())
                .build();
    }

    /** 只校验视图名，不真正渲染模板；redirect: 前缀仍由父类交给 RedirectView 处理。 */
    private static InternalResourceViewResolver noOpViewResolver() {
        return new InternalResourceViewResolver() {
            @Override
            protected View loadView(String viewName, Locale locale) {
                return (model, request, response) -> {
                };
            }
        };
    }

    @Test
    @DisplayName("根路径与 /index 均返回 index 视图，不调用 Service")
    void index_returnsIndexView() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"));
        mockMvc.perform(get("/index"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"));

        verifyNoInteractions(categoryService, productService);
    }

    @Test
    @DisplayName("/main 将分类导航、新品、精选分别放入对应 Model 属性")
    void main_putsServiceResultsIntoModel() throws Exception {
        CategoryNavigation navigation = new CategoryNavigation(1L, "DOG", "犬类", List.of());
        Product newProduct = product(501L, "新品犬粮");
        Product featuredProduct = product(601L, "精选猫砂");
        when(categoryService.getCategoryNavigation()).thenReturn(List.of(navigation));
        when(productService.getNewProducts()).thenReturn(List.of(newProduct));
        when(productService.getFeaturedProducts()).thenReturn(List.of(featuredProduct));

        mockMvc.perform(get("/main"))
                .andExpect(status().isOk())
                .andExpect(view().name("Main"))
                .andExpect(model().attribute("categoryNavigation", List.of(navigation)))
                .andExpect(model().attribute("newProducts", List.of(newProduct)))
                .andExpect(model().attribute("featuredProducts", List.of(featuredProduct)));

        verify(categoryService).getCategoryNavigation();
        verify(productService).getNewProducts();
        verify(productService).getFeaturedProducts();
    }

    @Test
    @DisplayName("未传筛选条件时使用默认参数查询，并把目录、选型、分页结果放入 Model")
    void category_withoutParams_usesDefaults() throws Exception {
        CategoryCatalog catalog = catalog();
        ProductListPage page = ProductListPage.of(List.of(), 1, 6, 0L,
                null, ProductType.ALL, null, ProductSort.DEFAULT);
        when(categoryService.getCategoryCatalog()).thenReturn(catalog);
        when(productService.getCategoryProducts(any(), any())).thenReturn(page);

        mockMvc.perform(get("/category"))
                .andExpect(status().isOk())
                .andExpect(view().name("Category"))
                .andExpect(model().attribute("categoryNavigation", catalog.topCategories()))
                .andExpect(model().attribute("listPage", page));

        ArgumentCaptor<CategoryPageParams> paramsCaptor =
                ArgumentCaptor.forClass(CategoryPageParams.class);
        ArgumentCaptor<CategoryCatalog.Selection> selectionCaptor =
                ArgumentCaptor.forClass(CategoryCatalog.Selection.class);
        verify(productService).getCategoryProducts(selectionCaptor.capture(), paramsCaptor.capture());

        CategoryPageParams params = paramsCaptor.getValue();
        assertThat(params.categoryId()).isNull();
        assertThat(params.productType()).isEqualTo(ProductType.ALL);
        assertThat(params.keyword()).isNull();
        assertThat(params.sort()).isEqualTo(ProductSort.DEFAULT);
        assertThat(params.page()).isEqualTo(1);
        assertThat(params.pageSize()).isEqualTo(CategoryPageParams.DEFAULT_PAGE_SIZE);

        CategoryCatalog.Selection selection = selectionCaptor.getValue();
        assertThat(selection.topCategoryId()).isNull();
        assertThat(selection.title()).isEqualTo("全部商品");
        assertThat(selection.productType()).isEqualTo(ProductType.ALL);
        assertThat(selection.categoryIds()).isNull();
        assertThat(selection.redirectTopCategoryId()).isNull();
    }

    @Test
    @DisplayName("筛选条件经 DTO 解析后原样传给 Service，并完成一级分类选型")
    void category_withFilters_passesParsedParamsToService() throws Exception {
        CategoryCatalog catalog = catalog();
        ProductListPage page = ProductListPage.of(List.of(), 2, 10, 12L,
                1L, ProductType.PETS, "猫", ProductSort.PRICE_ASC);
        when(categoryService.getCategoryCatalog()).thenReturn(catalog);
        when(productService.getCategoryProducts(any(), any())).thenReturn(page);

        mockMvc.perform(get("/category")
                        .param("categoryId", "1")
                        .param("productType", "PETS")
                        .param("keyword", " 猫 ")
                        .param("sort", "PRICE_ASC")
                        .param("page", "2")
                        .param("pageSize", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("Category"))
                .andExpect(model().attribute("listPage", page));

        ArgumentCaptor<CategoryPageParams> paramsCaptor =
                ArgumentCaptor.forClass(CategoryPageParams.class);
        ArgumentCaptor<CategoryCatalog.Selection> selectionCaptor =
                ArgumentCaptor.forClass(CategoryCatalog.Selection.class);
        verify(productService).getCategoryProducts(selectionCaptor.capture(), paramsCaptor.capture());

        CategoryPageParams params = paramsCaptor.getValue();
        assertThat(params.categoryId()).isEqualTo(1L);
        assertThat(params.productType()).isEqualTo(ProductType.PETS);
        assertThat(params.keyword()).isEqualTo("猫");
        assertThat(params.sort()).isEqualTo(ProductSort.PRICE_ASC);
        assertThat(params.page()).isEqualTo(2);
        assertThat(params.pageSize()).isEqualTo(10);

        CategoryCatalog.Selection selection = selectionCaptor.getValue();
        assertThat(selection.topCategoryId()).isEqualTo(1L);
        assertThat(selection.title()).isEqualTo("犬类");
        assertThat(selection.categoryIds()).containsExactly(101L);
        assertThat(selection.needsRedirect()).isFalse();
    }

    @Test
    @DisplayName("命中二级分类时 302 归一到一级，保留关键字、排序与页大小并丢弃页码")
    void category_secondaryCategory_redirectsToTopCategory() throws Exception {
        when(categoryService.getCategoryCatalog()).thenReturn(catalog());

        mockMvc.perform(get("/category")
                        .param("categoryId", "101")
                        .param("keyword", "猫")
                        .param("sort", "PRICE_DESC")
                        .param("page", "5")
                        .param("pageSize", "10"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/category?categoryId=1&productType=PETS"
                        + "&sort=PRICE_DESC&pageSize=10&keyword=%E7%8C%AB"))
                .andExpect(model().attributeDoesNotExist("listPage"));

        verify(productService, never()).getCategoryProducts(any(), any());
    }

    @Test
    @DisplayName("未知分类由统一异常出口翻译为 404 与 error/404 视图")
    void category_unknownCategory_returns404() throws Exception {
        when(categoryService.getCategoryCatalog()).thenReturn(catalog());

        mockMvc.perform(get("/category").param("categoryId", "999"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"))
                .andExpect(model().attribute("message", "分类不可用"));

        verifyNoInteractions(productService);
    }

    @Test
    @DisplayName("参数非法时在调用 Service 前返回 400 与 error/400 视图")
    void category_invalidParams_returns400WithoutServiceCalls() throws Exception {
        mockMvc.perform(get("/category").param("pageSize", "51"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error/400"))
                .andExpect(model().attribute("message", "pageSize 只允许 1—50"));

        verifyNoInteractions(categoryService, productService);
    }

    @Test
    @DisplayName("/product 将商品详情放入 Model 并返回 Product 视图")
    void product_validId_returnsProductViewWithDetail() throws Exception {
        ProductDetail detail = detail(1L);
        when(productService.getProductDetail(1L)).thenReturn(detail);

        mockMvc.perform(get("/product").param("id", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("Product"))
                .andExpect(model().attribute("product", detail));

        verify(productService).getProductDetail(1L);
        verifyNoInteractions(categoryService);
    }

    @Test
    @DisplayName("商品 id 缺失或空白时在调用 Service 前返回 400 与 error/400 视图")
    void product_missingId_returns400WithoutServiceCalls() throws Exception {
        mockMvc.perform(get("/product"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error/400"))
                .andExpect(model().attribute("message", "商品 id 不能为空"));
        mockMvc.perform(get("/product").param("id", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error/400"))
                .andExpect(model().attribute("message", "商品 id 不能为空"));

        verifyNoInteractions(categoryService, productService);
    }

    @Test
    @DisplayName("商品 id 格式非法、非正数或溢出时在调用 Service 前返回 400")
    void product_invalidId_returns400WithoutServiceCalls() throws Exception {
        for (String invalid : List.of("abc", "1.5", "0", "-1", "9223372036854775808")) {
            mockMvc.perform(get("/product").param("id", invalid))
                    .andExpect(status().isBadRequest())
                    .andExpect(view().name("error/400"))
                    .andExpect(model().attribute("message", "商品 id 格式非法"));
        }

        verifyNoInteractions(categoryService, productService);
    }

    @Test
    @DisplayName("商品不存在或已下架由统一异常出口翻译为 404 与 error/404 视图")
    void product_unavailable_returns404() throws Exception {
        when(productService.getProductDetail(8L))
                .thenThrow(new NotFoundException("商品不存在或已下架"));

        mockMvc.perform(get("/product").param("id", "8"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"))
                .andExpect(model().attribute("message", "商品不存在或已下架"));

        verify(productService).getProductDetail(8L);
        verifyNoInteractions(categoryService);
    }

    private static ProductDetail detail(long id) {
        return new ProductDetail(
                id, "K9-BGL-03", "比格犬", "详情页单测教学商品。", "详情第一行\n详情第二行",
                "images/products/cover.jpg", new BigDecimal("128.00"), 10, false,
                new CategoryPath(1L, "犬类", 101L, "宠物"),
                List.of(new ProductDetail.Image("images/products/K9-BGL-03/1.jpg", "教学展示图1")));
    }

    private static CategoryCatalog catalog() {
        return new CategoryCatalog(List.of(
                new CategoryCatalog.TopCategory(1L, "DOG", "犬类", List.of(
                        new CategoryCatalog.SubCategory(101L, "DOG_PETS", "宠物犬"),
                        new CategoryCatalog.SubCategory(102L, "DOG_SUPPLIES", "犬用用品"))),
                new CategoryCatalog.TopCategory(2L, "CAT", "猫类", List.of(
                        new CategoryCatalog.SubCategory(201L, "CAT_PETS", "宠物猫"),
                        new CategoryCatalog.SubCategory(202L, "CAT_SUPPLIES", "猫用用品")))));
    }

    private static Product product(long id, String name) {
        Product product = new Product();
        product.setId(id);
        product.setName(name);
        return product;
    }
}
