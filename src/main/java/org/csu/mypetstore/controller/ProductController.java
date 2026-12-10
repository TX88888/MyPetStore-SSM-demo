package org.csu.mypetstore.controller;

import org.csu.mypetstore.dto.CategoryCatalog;
import org.csu.mypetstore.dto.CategoryPageParams;
import org.csu.mypetstore.dto.ProductPageParams;
import org.csu.mypetstore.service.CategoryService;
import org.csu.mypetstore.service.ProductService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * 页面控制器：将原型 index、Main、Category 与 Product 挂到工程路由，URL 统一使用小写且不带 .html 后缀。
 * 页面数据由 Service 层查询后放入 Model，本控制器只做参数接收与视图组装，不编写业务规则。
 */
@Controller
public class ProductController {

    private final CategoryService categoryService;

    private final ProductService productService;

    public ProductController(CategoryService categoryService, ProductService productService) {
        this.categoryService = categoryService;
        this.productService = productService;
    }

    /**
     * 欢迎入口：根路径与 /index 均返回 index 模板。
     *
     * @return 视图名 index，解析为 templates/index.html
     */
    @GetMapping({"/", "/index"})
    public String index() {
        return "index";
    }

    /**
     * 商城首页：/main 调用 Service 取得分类导航、新品与精选，放入 Model 后返回 Main 模板。
     * 本方法只负责组装视图数据，过滤、排序与数量限制等规则由 Service 实现。
     *
     * @param model 视图模型，放入 categoryNavigation、newProducts、featuredProducts
     * @return 视图名 Main，解析为 templates/Main.html
     */
    @GetMapping("/main")
    public String main(Model model) {
        model.addAttribute("categoryNavigation", categoryService.getCategoryNavigation());
        model.addAttribute("newProducts", productService.getNewProducts());
        model.addAttribute("featuredProducts", productService.getFeaturedProducts());
        return "Main";
    }

    /**
     * 分类列表页：/category 接收筛选条件，完成分类选型与分页查询后返回 Category 模板。
     * 本方法只做参数接收、DTO/Service 调用与 Model 组装：
     * 默认值、去空白、边界校验与归一由 {@link CategoryPageParams} 负责；
     * 分类选型与二级分类归一由 {@link CategoryCatalog} 负责；
     * 筛选、排序与分页规则由 ProductService 负责。
     *
     * @param categoryId  分类 id，可为空，空表示全部商品
     * @param productType 商品类型，可为空，空表示全部
     * @param keyword     商品名称关键字，可为空
     * @param sort        排序方式，可为空，空表示默认排序
     * @param page        页码，可为空，空表示第 1 页
     * @param pageSize    每页条数，可为空，空表示默认 6 条
     * @param model       视图模型，放入 categoryNavigation、selection、listPage
     * @return 视图名 Category；命中二级分类时 302 归一到对应一级分类
     */
    @GetMapping("/category")
    public String category(@RequestParam(required = false) String categoryId,
                           @RequestParam(required = false) String productType,
                           @RequestParam(required = false) String keyword,
                           @RequestParam(required = false) String sort,
                           @RequestParam(required = false) String page,
                           @RequestParam(required = false) String pageSize,
                           Model model) {
        CategoryPageParams params =
                CategoryPageParams.parse(categoryId, productType, keyword, sort, page, pageSize);
        CategoryCatalog catalog = categoryService.getCategoryCatalog();
        CategoryCatalog.Selection selection =
                catalog.resolve(params.categoryId(), params.productType());

        // 命中二级分类：归一到「一级 + 生效类型」，保留关键字、排序与页大小，页码回到 1
        if (selection.needsRedirect()) {
            UriComponentsBuilder target = UriComponentsBuilder.fromPath("/category")
                    .queryParam("categoryId", selection.redirectTopCategoryId())
                    .queryParam("productType", selection.productType().name())
                    .queryParam("sort", params.sort().name())
                    .queryParam("pageSize", params.pageSize());
            if (params.keyword() != null) {
                target.queryParam("keyword", params.keyword());
            }
            return "redirect:" + target.build().encode().toUriString();
        }

        model.addAttribute("categoryNavigation", catalog.topCategories());
        model.addAttribute("selection", selection);
        model.addAttribute("listPage", productService.getCategoryProducts(selection, params));
        return "Category";
    }

    /**
     * 商品详情页：/product 接收商品 id，校验后查询详情并返回 Product 模板。
     * 本方法只做参数接收、DTO 校验与 Model 组装：
     * id 的缺省、格式与范围校验由 {@link ProductPageParams} 负责；
     * 上架校验、分类路径、相册排序与售罄判断由 ProductService 负责，本层不重复查询分类与相册。
     *
     * @param id    商品 id，可为空；为空或格式非法由 DTO 抛出参数异常
     * @param model 视图模型，放入 product
     * @return 视图名 Product，解析为 templates/Product.html
     */
    @GetMapping("/product")
    public String product(@RequestParam(required = false) String id, Model model) {
        ProductPageParams params = ProductPageParams.parse(id);
        model.addAttribute("product", productService.getProductDetail(params.id()));
        return "Product";
    }
}
