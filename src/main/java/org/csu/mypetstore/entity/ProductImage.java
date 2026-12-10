package org.csu.mypetstore.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/**
 * product_image 表的实体：商品详情相册，只存图片路径与展示顺序，封面单独存在 product 表。
 */
@Getter
@Setter
@TableName("product_image")
public class ProductImage {

    /** BIGINT 自增主键，插入前为空，由数据库回填。 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 所属商品，外键指向 product.id，有引用时不允许删除商品。 */
    private Long productId;

    /** 站内静态资源相对路径，非空。 */
    private String imagePath;

    /** 图片替代文本，可为空。 */
    private String altText;

    /** 相册内展示顺序，数值越小越靠前，非空默认 0。 */
    private Integer sortOrder;
}
