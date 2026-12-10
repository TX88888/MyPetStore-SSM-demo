package org.csu.mypetstore.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * 商品详情页的数据契约，只保留详情页展示所需字段。
 * 状态、版本号、时间戳等详情页不展示的字段不进入该对象。
 *
 * <p>封面回退、相册排序与售罄判断由 Service 在组装时完成，本对象只承载结果。</p>
 *
 * @param id           商品 id（product.id）
 * @param sku          销售编码，创建后不修改
 * @param name         商品名称
 * @param summary      一句话简介
 * @param description  纯文本详情，模板转义展示
 * @param coverImage   封面图站内相对路径，可能为空，由模板兜底
 * @param price        售价，人民币两位小数
 * @param stock        当前库存
 * @param soldOut      是否售罄，库存为 0 即视为售罄
 * @param categoryPath 面包屑分类路径
 * @param images       详情相册，按展示顺序排列；可为空
 */
public record ProductDetail(
        Long id,
        String sku,
        String name,
        String summary,
        String description,
        String coverImage,
        BigDecimal price,
        int stock,
        boolean soldOut,
        CategoryPath categoryPath,
        List<Image> images) {

    /**
     * 相册中的一张图片。
     *
     * @param path    站内静态资源相对路径
     * @param altText 替代文本，可为空
     */
    public record Image(
            String path,
            String altText) {
    }
}
