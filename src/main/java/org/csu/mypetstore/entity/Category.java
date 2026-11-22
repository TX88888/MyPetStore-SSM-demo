package org.csu.mypetstore.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * category 表的实体：固定两级商品分类。
 */
@Getter
@Setter
@TableName("category")
public class Category {

    /** BIGINT 自增主键，插入前为空，由数据库回填。 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 全局唯一编码，创建后不修改。 */
    private String code;

    /** 父分类 ID：一级为空，二级指向一级，创建后不修改。 */
    private Long parentId;

    /**
     * 数据库生成列 COALESCE(parent_id, 0)，仅作约束辅助；实体只读，插入与更新均不写入。
     */
    @TableField(value = "parent_key", insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER)
    private Long parentKey;

    private String name;

    private Integer sortOrder;

    /** 由数据库 DEFAULT CURRENT_TIMESTAMP 维护，实体只做查询读取。 */
    private LocalDateTime createdAt;

    /** 由数据库 ON UPDATE CURRENT_TIMESTAMP 维护，实体只做查询读取。 */
    private LocalDateTime updatedAt;
}
