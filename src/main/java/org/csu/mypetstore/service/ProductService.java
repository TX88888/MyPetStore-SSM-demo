package org.csu.mypetstore.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.csu.mypetstore.entity.Product;
import org.csu.mypetstore.mapper.ProductMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 商品业务：首页商品栏目的只读查询。
 */
@Service
public class ProductService {

    /** 上架状态值，仅该状态商品可展示。 */
    private static final String STATUS_ON_SALE = "ON_SALE";

    /** “新品上架”栏目最多展示数量。 */
    private static final int NEW_PRODUCTS_LIMIT = 3;

    /** “精选推荐”栏目最多展示数量。 */
    private static final int FEATURED_PRODUCTS_LIMIT = 4;

    private final ProductMapper productMapper;

    public ProductService(ProductMapper productMapper) {
        this.productMapper = productMapper;
    }

    /**
     * 首页“新品上架”栏目查询。
     * 只取 ON_SALE 商品，按 created_at、id 倒序，最多 3 项；
     * created_at 表示最近录入时间，不代表本周销量或首次上架时间；
     * 上架但零库存的商品同样返回展示（不按库存过滤）。
     * 工程未配置 MyBatis-Plus 分页拦截器，故使用数据库端 LIMIT 限制条数，不加载整表。
     *
     * @return 新品商品列表，最多 3 项；无上架商品时返回空列表
     */
    public List<Product> getNewProducts() {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Product::getStatus, STATUS_ON_SALE)
                .orderByDesc(Product::getCreatedAt, Product::getId)
                .last("LIMIT " + NEW_PRODUCTS_LIMIT);
        return productMapper.selectList(wrapper);
    }

    /**
     * 首页“精选推荐”栏目查询。
     * 只取 ON_SALE 商品，按 sort_order、id 升序，最多 4 项；
     * sort_order 为管理员人工设置的展示顺序，所有游客看到相同结果，不做个性化、不使用推荐算法或销量统计，也不依赖登录；
     * 允许与“新品上架”栏目出现相同商品（不去重）。
     * 工程未配置 MyBatis-Plus 分页拦截器，故使用数据库端 LIMIT 限制条数，不加载整表。
     *
     * @return 精选商品列表，最多 4 项；无上架商品时返回空列表
     */
    public List<Product> getFeaturedProducts() {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Product::getStatus, STATUS_ON_SALE)
                .orderByAsc(Product::getSortOrder, Product::getId)
                .last("LIMIT " + FEATURED_PRODUCTS_LIMIT);
        return productMapper.selectList(wrapper);
    }
}
