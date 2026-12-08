package org.csu.mypetstore.dto;

import org.csu.mypetstore.enums.ProductType;
import org.csu.mypetstore.exception.NotFoundException;

import java.util.List;

/**
 * 分类列表页的分类目录：五个一级分类及其二级分类。
 * 由 CategoryService 一次查询全部分类后在内存组装，选型解析不再访问数据库。
 *
 * @param topCategories 一级分类列表，按 sort_order、id 升序
 */
public record CategoryCatalog(List<TopCategory> topCategories) {

    private static final String ALL_TITLE = "全部商品";

    /**
     * 一级分类及其二级分类。
     *
     * @param id       一级分类 id（category.id）
     * @param code     一级分类编码
     * @param name     一级分类名称
     * @param children 该一级下的二级分类，按 sort_order、id 升序
     */
    public record TopCategory(
            Long id,
            String code,
            String name,
            List<SubCategory> children) {
    }

    /**
     * 二级分类。
     *
     * @param id   二级分类 id（category.id）
     * @param code 二级分类编码，后缀 _PETS / _SUPPLIES 表示商品类型
     * @param name 二级分类名称
     */
    public record SubCategory(
            Long id,
            String code,
            String name) {
    }

    /**
     * 选型结果：把「分类 id + 类型」翻译成本次查询要用的二级分类 id 集合。
     *
     * @param topCategoryId         生效的一级分类 id，未选分类时为 null
     * @param title                 页面标题
     * @param productType           生效类型
     * @param categoryIds           要查询的二级分类 id；为 null 表示不按分类过滤
     * @param redirectTopCategoryId 非 null 表示请求命中的是二级分类，需要重定向到该一级
     */
    public record Selection(
            Long topCategoryId,
            String title,
            ProductType productType,
            List<Long> categoryIds,
            Long redirectTopCategoryId) {

        /** 请求命中的是二级分类，页面需要 302 归一到「一级 + 类型」。 */
        public boolean needsRedirect() {
            return redirectTopCategoryId != null;
        }
    }

    /**
     * 解析请求的分类与类型，得到本次列表查询的分类范围。
     * 未传分类时不按分类过滤；命中一级分类时取该一级下匹配类型的二级；
     * 命中二级分类时归一为「一级 + 类型」，并标记需要重定向；
     * 分类 id 在目录中不存在时抛出 {@link NotFoundException}。
     *
     * @param categoryId  请求的分类 id，可为 null
     * @param productType 请求的类型，非 null
     * @return 选型结果
     */
    public Selection resolve(Long categoryId, ProductType productType) {
        if (categoryId == null) {
            return new Selection(null, ALL_TITLE, productType, categoryIdsOf(productType), null);
        }
        for (TopCategory top : topCategories) {
            if (top.id().equals(categoryId)) {
                return new Selection(top.id(), top.name(), productType,
                        categoryIdsOf(top, productType), null);
            }
            for (SubCategory sub : top.children()) {
                if (sub.id().equals(categoryId)) {
                    // 显式类型优先；未指定类型时由二级 code 后缀推断
                    ProductType effective = productType.isAll() ? typeOf(sub) : productType;
                    return new Selection(top.id(), top.name(), effective,
                            List.of(sub.id()), top.id());
                }
            }
        }
        throw new NotFoundException("分类不可用");
    }

    /** 跨全部一级收集指定类型的二级分类 id；类型为「全部」时返回 null，表示不按分类过滤。 */
    private List<Long> categoryIdsOf(ProductType productType) {
        if (productType.isAll()) {
            return null;
        }
        return topCategories.stream()
                .flatMap(top -> top.children().stream())
                .filter(sub -> productType.matchesChildCode(sub.code()))
                .map(SubCategory::id)
                .toList();
    }

    /** 取指定一级下匹配类型的二级分类 id；类型为「全部」时返回该一级的全部二级。 */
    private List<Long> categoryIdsOf(TopCategory top, ProductType productType) {
        return top.children().stream()
                .filter(sub -> productType.isAll() || productType.matchesChildCode(sub.code()))
                .map(SubCategory::id)
                .toList();
    }

    /** 由二级分类 code 后缀推断类型，无法识别时兜底为「全部」。 */
    private static ProductType typeOf(SubCategory sub) {
        if (ProductType.PETS.matchesChildCode(sub.code())) {
            return ProductType.PETS;
        }
        if (ProductType.SUPPLIES.matchesChildCode(sub.code())) {
            return ProductType.SUPPLIES;
        }
        return ProductType.ALL;
    }
}
