package org.csu.mypetstore.dto;

import java.util.List;

/**
 * 首页分类导航项：一个一级分类及其二级分类列表。
 * 只保留导航所需字段（id、code、name），由一次读取全部分类后在内存组装，不额外查库。
 *
 * @param id       一级分类 id（category.id）
 * @param code     一级分类编码
 * @param name     一级分类名称
 * @param children 该一级下的二级分类，按 sort_order、id 升序
 */
public record CategoryNavigation(
        Long id,
        String code,
        String name,
        List<SubCategory> children
) {

    /**
     * 二级分类导航项。
     *
     * @param id   二级分类 id（category.id）
     * @param code 二级分类编码
     * @param name 二级分类名称
     */
    public record SubCategory(
            Long id,
            String code,
            String name
    ) {
    }
}
