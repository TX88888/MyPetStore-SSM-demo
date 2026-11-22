package org.csu.mypetstore.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.csu.mypetstore.dto.CategoryNavigation;
import org.csu.mypetstore.entity.Category;
import org.csu.mypetstore.mapper.CategoryMapper;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 首页分类导航业务：一次读取全部分类，按 sort_order、id 升序，在内存中组织一级及其二级分类。
 */
@Service
public class CategoryService {

    private final CategoryMapper categoryMapper;

    public CategoryService(CategoryMapper categoryMapper) {
        this.categoryMapper = categoryMapper;
    }

    /**
     * 构建首页分类导航。
     * 只发起一次查询取回全部 category，避免对每个一级分类单独查询子分类；
     * 一级为 parent_id 为空的分类，二级按 parent_id 归入对应一级。
     * 由于结果集已按 sort_order、id 升序，一级顺序与每个一级的二级顺序均保持该升序。
     *
     * @return 一级分类导航列表，无分类时返回空列表
     */
    public List<CategoryNavigation> getCategoryNavigation() {
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(Category::getSortOrder, Category::getId);
        List<Category> all = categoryMapper.selectList(wrapper);

        // 二级分类按父 ID 分组，保留查询顺序（LinkedHashMap + 有序流）
        Map<Long, List<Category>> childrenByParent = all.stream()
                .filter(c -> c.getParentId() != null)
                .collect(Collectors.groupingBy(Category::getParentId,
                        LinkedHashMap::new, Collectors.toList()));

        return all.stream()
                .filter(c -> c.getParentId() == null)
                .map(top -> new CategoryNavigation(
                        top.getId(),
                        top.getCode(),
                        top.getName(),
                        childrenByParent.getOrDefault(top.getId(), List.of()).stream()
                                .map(sub -> new CategoryNavigation.SubCategory(
                                        sub.getId(), sub.getCode(), sub.getName()))
                                .toList()))
                .toList();
    }
}
