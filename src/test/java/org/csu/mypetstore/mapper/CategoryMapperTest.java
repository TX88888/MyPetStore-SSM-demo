package org.csu.mypetstore.mapper;

import org.csu.mypetstore.entity.Category;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * CategoryMapper 真实数据库集成测试：使用 dev 配置只读已有教学数据（id=101 二级分类），
 * 直接调用 BaseMapper.selectById，验证表名/主键、下划线字段、父分类、生成列 parent_key 与时间类型映射。
 */
@SpringBootTest
@ActiveProfiles({"dev", "local"})
class CategoryMapperTest {

    @Autowired
    private CategoryMapper categoryMapper;

    @Test
    @DisplayName("selectById 读取二级分类：父分类、生成列与时间映射正确（只读教学数据 id=101）")
    void selectById_secondLevelCategory_mapsFields() {
        Category category = categoryMapper.selectById(101L);

        assertThat(category).isNotNull();
        assertThat(category.getId()).isEqualTo(101L);
        assertThat(category.getCode()).isEqualTo("DOGS_PETS");
        assertThat(category.getName()).isEqualTo("宠物");
        assertThat(category.getSortOrder()).isEqualTo(10);

        // 二级分类的父分类指向一级 DOGS(id=1)
        assertThat(category.getParentId()).isEqualTo(1L);
        // parent_key 为数据库生成列 COALESCE(parent_id,0)：可读取，不作为可写字段
        assertThat(category.getParentKey()).isEqualTo(1L);

        // DATETIME 映射为 LocalDateTime，由数据库默认值维护
        assertThat(category.getCreatedAt()).isNotNull();
        assertThat(category.getUpdatedAt()).isNotNull();
    }
}
