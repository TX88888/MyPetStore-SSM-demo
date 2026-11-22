package org.csu.mypetstore.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 页面控制器：将原型 index 与 Main 挂到工程路由，仅返回静态模板，不接入数据库或其他业务。
 * URL 统一使用小写且不带 .html 后缀。
 */
@Controller
public class ProductController {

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
     * 商城首页：/main 返回 Main 模板。
     *
     * @return 视图名 Main，解析为 templates/Main.html
     */
    @GetMapping("/main")
    public String main() {
        return "Main";
    }
}
