package org.csu.mypetstore.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * product 表的实体：一个商品对应一个可销售 SKU，下架代替删除。
 */
@Getter
@Setter
@TableName("product")
public class Product {

    /** BIGINT 自增主键，插入前为空，由数据库回填。 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 唯一销售编码，创建后不修改。 */
    private String sku;

    /** 所属分类，必须归属二级分类。 */
    private Long categoryId;

    private String name;

    private String summary;

    /** 纯文本详情，模板转义展示。 */
    private String description;

    /** 站内静态资源相对路径。 */
    private String coverImage;

    /** DECIMAL(12,2) 金额，使用 BigDecimal 避免浮点误差。 */
    private BigDecimal price;

    /** 可销售库存：下单扣减，未支付取消恢复。 */
    private Integer stock;

    /** DRAFT 或 ON_SALE。 */
    private String status;

    private Integer sortOrder;

    /** BIGINT 版本号，所有商品写操作显式递增，用于防止旧值覆盖。 */
    private Long version;

    /** 由数据库 DEFAULT CURRENT_TIMESTAMP 维护，实体只做查询读取。 */
    private LocalDateTime createdAt;

    /** 由数据库 ON UPDATE CURRENT_TIMESTAMP 维护，实体只做查询读取。 */
    private LocalDateTime updatedAt;
}
