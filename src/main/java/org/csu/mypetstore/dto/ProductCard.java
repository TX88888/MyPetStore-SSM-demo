package org.csu.mypetstore.dto;

import org.csu.mypetstore.entity.Product;

import java.math.BigDecimal;

/**
 * 分类列表页的商品卡片，只保留卡片展示所需字段。
 * 描述、状态、版本号、时间戳等列表不展示的字段不进入该对象。
 *
 * @param id         商品 id（product.id），用于拼接详情页链接
 * @param sku        销售编码，创建后不修改
 * @param name       商品名称
 * @param summary    一句话简介
 * @param coverImage 封面图站内相对路径
 * @param price      售价，人民币两位小数
 * @param stock      当前库存
 * @param soldOut    是否售罄，库存为 0 即视为售罄；售罄商品仍保留在列表中
 */
public record ProductCard(
        Long id,
        String sku,
        String name,
        String summary,
        String coverImage,
        BigDecimal price,
        int stock,
        boolean soldOut) {

    /**
     * 由商品实体映射为列表卡片。
     * stock 理论上不为空（数据库 NOT NULL DEFAULT 0），此处仍按 null 兜底为 0，避免拆箱异常。
     *
     * @param product 商品实体，非 null
     * @return 列表卡片
     */
    public static ProductCard from(Product product) {
        int stock = product.getStock() == null ? 0 : product.getStock();
        return new ProductCard(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getSummary(),
                product.getCoverImage(),
                product.getPrice(),
                stock,
                stock == 0);
    }
}
