package org.csu.mypetstore.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.csu.mypetstore.dto.CategoryCatalog;
import org.csu.mypetstore.dto.CategoryPageParams;
import org.csu.mypetstore.dto.CategoryPath;
import org.csu.mypetstore.dto.ProductCard;
import org.csu.mypetstore.dto.ProductDetail;
import org.csu.mypetstore.dto.ProductListPage;
import org.csu.mypetstore.entity.Product;
import org.csu.mypetstore.entity.ProductImage;
import org.csu.mypetstore.enums.ProductSort;
import org.csu.mypetstore.exception.NotFoundException;
import org.csu.mypetstore.mapper.ProductImageMapper;
import org.csu.mypetstore.mapper.ProductMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 商品业务：首页商品栏目、分类列表页与商品详情的只读查询。
 */
@Service
public class ProductService {

    /** 上架状态值，仅该状态商品可展示。 */
    private static final String STATUS_ON_SALE = "ON_SALE";

    /** “新品上架”栏目最多展示数量。 */
    private static final int NEW_PRODUCTS_LIMIT = 3;

    /** “精选推荐”栏目最多展示数量。 */
    private static final int FEATURED_PRODUCTS_LIMIT = 4;

    private final ProductMapper productMapper;
    private final ProductImageMapper productImageMapper;
    private final CategoryService categoryService;

    public ProductService(ProductMapper productMapper,
                          ProductImageMapper productImageMapper,
                          CategoryService categoryService) {
        this.productMapper = productMapper;
        this.productImageMapper = productImageMapper;
        this.categoryService = categoryService;
    }

    /**
     * 首页“新品上架”栏目查询。
     * 只取 ON_SALE 商品，按 created_at、id 倒序，最多 3 项；
     * created_at 表示最近录入时间，不代表本周销量或首次上架时间；
     * 上架但零库存的商品同样返回展示（不按库存过滤）。
     * 工程未配置 MyBatis-Plus 分页拦截器，故使用数据库端 LIMIT 限制条数，不加载整表。
     *
     * @return 新品商品列表，最多 3 项；无上架商品时返回空列表
     */
    public List<Product> getNewProducts() {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Product::getStatus, STATUS_ON_SALE)
                .orderByDesc(Product::getCreatedAt, Product::getId)
                .last("LIMIT " + NEW_PRODUCTS_LIMIT);
        return productMapper.selectList(wrapper);
    }

    /**
     * 首页“精选推荐”栏目查询。
     * 只取 ON_SALE 商品，按 sort_order、id 升序，最多 4 项；
     * sort_order 为管理员人工设置的展示顺序，所有游客看到相同结果，不做个性化、不使用推荐算法或销量统计，也不依赖登录；
     * 允许与“新品上架”栏目出现相同商品（不去重）。
     * 工程未配置 MyBatis-Plus 分页拦截器，故使用数据库端 LIMIT 限制条数，不加载整表。
     *
     * @return 精选商品列表，最多 4 项；无上架商品时返回空列表
     */
    public List<Product> getFeaturedProducts() {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Product::getStatus, STATUS_ON_SALE)
                .orderByAsc(Product::getSortOrder, Product::getId)
                .last("LIMIT " + FEATURED_PRODUCTS_LIMIT);
        return productMapper.selectList(wrapper);
    }

    /**
     * 分类列表页的商品分页查询。
     * 只查 ON_SALE 商品，零库存商品仍然返回，是否售罄由卡片自行标记；
     * 分类范围由 {@link CategoryCatalog.Selection} 给出：categoryIds 为 null 时不按分类过滤，
     * 为空列表时直接返回空页，不会退化成查全部；
     * 关键词为空不加名称条件，非空时按 name 包含匹配，并把 !、%、_ 按字面量处理；
     * 排序只接受 {@link ProductSort} 白名单枚举，不拼接任意字段；
     * 页码超过末页时返回空列表，但 total 与 totalPages 仍为该筛选条件下的真实值。
     * page 与 pageSize 的合法性已在 {@link CategoryPageParams} 校验，本层只做防御性兼容。
     *
     * @param selection 分类选型结果，非 null
     * @param params    查询参数，非 null
     * @return 一页商品及分页状态
     */
    public ProductListPage getCategoryProducts(CategoryCatalog.Selection selection,
                                               CategoryPageParams params) {
        int page = Math.max(params.page(), 1);
        int pageSize = normalizePageSize(params.pageSize());
        String keyword = normalizeKeyword(params.keyword());

        List<Long> categoryIds = selection.categoryIds();
        // 空列表表示当前分类组合下没有任何二级分类，直接返回空页，不下发 IN ()、也不退化成查全部
        if (categoryIds != null && categoryIds.isEmpty()) {
            return ProductListPage.of(List.of(), page, pageSize, 0L,
                    selection.topCategoryId(), selection.productType(), keyword, params.sort());
        }

        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Product::getStatus, STATUS_ON_SALE);
        if (categoryIds != null) {
            wrapper.in(Product::getCategoryId, categoryIds);
        }
        if (keyword != null) {
            wrapper.apply("name LIKE CONCAT('%', {0}, '%') ESCAPE '!'", escapeLike(keyword));
        }
        applySort(wrapper, params.sort());

        // 记录与总数使用同一个 wrapper，分页插件自动生成 LIMIT 与 COUNT
        Page<Product> result = productMapper.selectPage(new Page<>(page, pageSize), wrapper);
        List<ProductCard> items = result.getRecords().stream()
                .map(ProductCard::from)
                .toList();

        return ProductListPage.of(items, page, pageSize, result.getTotal(),
                selection.topCategoryId(), selection.productType(), keyword, params.sort());
    }

    /**
     * 商品详情页查询。
     * 只允许 ON_SALE 商品，不存在与已下架统一抛出 NotFoundException，不向用户暴露下架状态；
     * 分类路径来自 {@link CategoryService} 的分类目录，商品分类缺失时按不可用处理，不伪造名称；
     * 相册按 sort_order、id 升序，相册为空时回退封面，封面为空则返回空相册由模板兜底；
     * 零库存商品仍可查看详情，{@code soldOut} 为 true；
     * 本方法只读，不修改库存。
     *
     * @param id 商品 id
     * @return 商品详情
     * @throws NotFoundException 商品不存在、已下架或商品分类不可用
     */
    public ProductDetail getProductDetail(Long id) {
        Product product = productMapper.selectById(id);
        if (product == null || !STATUS_ON_SALE.equals(product.getStatus())) {
            throw new NotFoundException("商品不存在或已下架");
        }

        CategoryPath categoryPath = resolveCategoryPath(
                categoryService.getCategoryCatalog(), product.getCategoryId());
        int stock = product.getStock() == null ? 0 : product.getStock();

        return new ProductDetail(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getSummary(),
                product.getDescription(),
                product.getCoverImage(),
                product.getPrice(),
                stock,
                stock <= 0,
                categoryPath,
                loadAlbum(product));
    }

    /** pageSize 防御：非法值回退默认值，超上限截到上限，不新增异常口径。 */
    private static int normalizePageSize(int pageSize) {
        if (pageSize < 1) {
            return CategoryPageParams.DEFAULT_PAGE_SIZE;
        }
        return Math.min(pageSize, CategoryPageParams.MAX_PAGE_SIZE);
    }

    /** 关键词防御：去首尾空白，空白串归为 null，表示不加名称条件。 */
    private static String normalizeKeyword(String keyword) {
        if (keyword == null) {
            return null;
        }
        String trimmed = keyword.strip();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /**
     * 转义 LIKE 的通配符，配合 SQL 中的 ESCAPE '!' 使用。
     * 必须先转义转义符本身，否则后两步插入的 ! 会被重复转义。
     */
    private static String escapeLike(String keyword) {
        return keyword.replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
    }

    /** 排序白名单映射：枚举到固定字段组合，不接收任意 SQL 片段。 */
    private static void applySort(LambdaQueryWrapper<Product> wrapper, ProductSort sort) {
        ProductSort effective = sort == null ? ProductSort.DEFAULT : sort;
        switch (effective) {
            case PRICE_ASC -> wrapper.orderByAsc(Product::getPrice, Product::getId);
            case PRICE_DESC -> wrapper.orderByDesc(Product::getPrice).orderByAsc(Product::getId);
            case NEWEST -> wrapper.orderByDesc(Product::getCreatedAt, Product::getId);
            default -> wrapper.orderByAsc(Product::getSortOrder, Product::getId);
        }
    }

    /** 在分类目录中定位二级分类及其一级父分类；缺失时不伪造名称，按不可用处理。 */
    private static CategoryPath resolveCategoryPath(CategoryCatalog catalog, Long categoryId) {
        if (categoryId != null) {
            for (CategoryCatalog.TopCategory top : catalog.topCategories()) {
                for (CategoryCatalog.SubCategory sub : top.children()) {
                    if (sub.id().equals(categoryId)) {
                        return new CategoryPath(top.id(), top.name(), sub.id(), sub.name());
                    }
                }
            }
        }
        throw new NotFoundException("商品分类不可用");
    }

    /**
     * 读取相册并按 sort_order、id 升序映射；相册为空时回退封面，
     * 封面为空则返回空列表，由模板回退到站内占位图。
     */
    private List<ProductDetail.Image> loadAlbum(Product product) {
        List<ProductImage> album = productImageMapper.selectList(new LambdaQueryWrapper<ProductImage>()
                .eq(ProductImage::getProductId, product.getId())
                .orderByAsc(ProductImage::getSortOrder, ProductImage::getId));
        if (!album.isEmpty()) {
            return album.stream()
                    .map(image -> new ProductDetail.Image(image.getImagePath(), image.getAltText()))
                    .toList();
        }
        String cover = product.getCoverImage();
        if (cover == null || cover.isBlank()) {
            return List.of();
        }
        return List.of(new ProductDetail.Image(cover, product.getName()));
    }
}
