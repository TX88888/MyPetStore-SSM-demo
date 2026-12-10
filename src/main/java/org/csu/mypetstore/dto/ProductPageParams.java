package org.csu.mypetstore.dto;

import org.csu.mypetstore.exception.BadRequestException;

/**
 * 商品详情页的请求参数：只包含商品 id。
 *
 * <p>id 缺失或空白视为未传，返回 400；非数字、0、负数或超出 Long 范围同样返回 400，
 * 不做任何截断或兜底转换。</p>
 *
 * @param id 商品 id（product.id），已校验为正数
 */
public record ProductPageParams(Long id) {

    /**
     * 解析并校验请求中的商品 id。
     *
     * @param raw 原始请求参数，可为 null
     * @return 解析后的参数
     * @throws BadRequestException id 为空或格式非法
     */
    public static ProductPageParams parse(String raw) {
        return new ProductPageParams(parseId(raw));
    }

    private static Long parseId(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BadRequestException("商品 id 不能为空");
        }
        long value;
        try {
            value = Long.parseLong(raw);
        } catch (NumberFormatException e) {
            throw new BadRequestException("商品 id 格式非法");
        }
        if (value <= 0) {
            throw new BadRequestException("商品 id 格式非法");
        }
        return value;
    }
}
