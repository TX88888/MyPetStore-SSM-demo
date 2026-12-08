package org.csu.mypetstore.dto;

import org.csu.mypetstore.enums.ProductSort;
import org.csu.mypetstore.enums.ProductType;

import java.util.List;

/**
 * 分类列表页的一页数据：当前页商品、分页状态，以及回显筛选条件所需的入参。
 *
 * totalPages 固定口径：total 为 0 时 totalPages 为 0，表示没有任何可翻页的页；
 * total 大于 0 时为 total / pageSize 向上取整。
 * 页码超过末页时 items 为空，但 total 与 totalPages 仍为该筛选条件下的真实值。
 *
 * @param items       当前页商品卡片，可能为空
 * @param page        当前页码，从 1 开始
 * @param pageSize    每页条数
 * @param total       该筛选条件下的商品总数
 * @param totalPages  总页数，total 为 0 时为 0
 * @param hasPrevious 是否存在上一页，page 大于 1 时为 true
 * @param hasNext     是否存在下一页，page 小于 totalPages 时为 true
 * @param categoryId  生效的一级分类 id，未选分类时为 null，用于分页链接回显
 * @param productType 生效的商品类型，用于分页链接回显
 * @param keyword     名称关键词，未筛选时为 null，用于表单回显
 * @param sort        当前排序方式，用于下拉框回显
 */
public record ProductListPage(
        List<ProductCard> items,
        int page,
        int pageSize,
        long total,
        int totalPages,
        boolean hasPrevious,
        boolean hasNext,
        Long categoryId,
        ProductType productType,
        String keyword,
        ProductSort sort) {

    /**
     * 由查询结果组装一页数据，统一计算 totalPages、hasPrevious、hasNext。
     *
     * @param items       当前页商品卡片
     * @param page        当前页码
     * @param pageSize    每页条数
     * @param total       商品总数
     * @param categoryId  生效的一级分类 id
     * @param productType 生效的商品类型
     * @param keyword     名称关键词
     * @param sort        排序方式
     * @return 一页数据
     */
    public static ProductListPage of(List<ProductCard> items,
                                     int page,
                                     int pageSize,
                                     long total,
                                     Long categoryId,
                                     ProductType productType,
                                     String keyword,
                                     ProductSort sort) {
        int totalPages = total == 0 ? 0 : (int) ((total + pageSize - 1) / pageSize);
        return new ProductListPage(
                List.copyOf(items),
                page,
                pageSize,
                total,
                totalPages,
                page > 1,
                page < totalPages,
                categoryId,
                productType,
                keyword,
                sort);
    }
}
