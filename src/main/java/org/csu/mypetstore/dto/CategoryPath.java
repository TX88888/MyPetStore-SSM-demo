package org.csu.mypetstore.dto;

/**
 * 商品详情页的面包屑分类路径：首页 → 一级分类 → 二级分类 → 商品名称。
 *
 * @param topId        一级分类 id（category.id）
 * @param topName      一级分类名称
 * @param categoryId   二级分类 id（category.id）
 * @param categoryName 二级分类名称
 */
public record CategoryPath(
        Long topId,
        String topName,
        Long categoryId,
        String categoryName) {
}
