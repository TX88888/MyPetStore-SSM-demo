package org.csu.mypetstore.controller;

import org.csu.mypetstore.service.CategoryService;
import org.csu.mypetstore.service.ProductService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 页面控制器：将原型 index 与 Main 挂到工程路由，URL 统一使用小写且不带 .html 后缀。
 * Main 页面数据由 Service 层查询后放入 Model，本控制器不编写查询规则。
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
}
