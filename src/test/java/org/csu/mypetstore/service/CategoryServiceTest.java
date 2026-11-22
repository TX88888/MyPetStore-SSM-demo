package org.csu.mypetstore.service;

import org.csu.mypetstore.dto.CategoryNavigation;
import org.csu.mypetstore.entity.Category;
import org.csu.mypetstore.mapper.CategoryMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Comparator;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * CategoryService 真实数据库集成测试：使用 dev 配置只读已有教学数据。
 * 复用 CategoryMapper 读取全部分类，在 Java 中独立计算一级顺序及其二级分组，
 * 再与 getCategoryNavigation 的结果核对分组与排序，不重置数据库、不模拟数据读取。
 */
@SpringBootTest
@ActiveProfiles({"dev", "local"})
class CategoryServiceTest {

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private CategoryMapper categoryMapper;

    @Test
    @DisplayName("getCategoryNavigation 的一级顺序与各一级下二级分组与 Java 独立计算一致")
    void getCategoryNavigation_groupsAndOrdersLikeIndependentComputation() {
        List<Category> all = categoryMapper.selectList(null);
        assertThat(all).isNotEmpty();

        Comparator<Category> bySortThenId =
                Comparator.comparing(Category::getSortOrder).thenComparing(Category::getId);

        // 一级：parent_id 为空，按 sort_order、id 升序
        List<Category> expectedTops = all.stream()
                .filter(c -> c.getParentId() == null)
                .sorted(bySortThenId)
                .toList();
        // 二级池：parent_id 非空
        List<Category> allSubs = all.stream()
                .filter(c -> c.getParentId() != null)
                .toList();

        List<CategoryNavigation> actual = categoryService.getCategoryNavigation();

        // 一级数量与顺序
        assertThat(actual).hasSize(expectedTops.size());
        for (int i = 0; i < expectedTops.size(); i++) {
            Category top = expectedTops.get(i);
            CategoryNavigation node = actual.get(i);

            assertThat(node.id()).isEqualTo(top.getId());
            assertThat(node.code()).isEqualTo(top.getCode());
            assertThat(node.name()).isEqualTo(top.getName());

            // 该一级下的二级：按 parent_id 归属，且按 sort_order、id 升序
            List<Category> expectedChildren = allSubs.stream()
                    .filter(c -> c.getParentId().equals(top.getId()))
                    .sorted(bySortThenId)
                    .toList();

            assertThat(node.children()).hasSize(expectedChildren.size());
            for (int j = 0; j < expectedChildren.size(); j++) {
                Category sub = expectedChildren.get(j);
                CategoryNavigation.SubCategory child = node.children().get(j);
                assertThat(child.id()).isEqualTo(sub.getId());
                assertThat(child.code()).isEqualTo(sub.getCode());
                assertThat(child.name()).isEqualTo(sub.getName());
            }
        }
    }
}
