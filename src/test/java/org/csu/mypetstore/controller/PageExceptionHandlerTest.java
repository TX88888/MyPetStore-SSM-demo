package org.csu.mypetstore.controller;

import org.csu.mypetstore.exception.BadRequestException;
import org.csu.mypetstore.exception.ForbiddenException;
import org.csu.mypetstore.exception.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Controller;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * 统一异常出口测试：只验证状态码、视图名与提示文案，不启动 Spring、不渲染模板。
 */
class PageExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TestPageController())
                .setControllerAdvice(new PageExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("参数错误统一返回 400 状态与 error/400 视图，并携带提示")
    void badRequest_mapsTo400Page() throws Exception {
        mockMvc.perform(get("/test/bad-request"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error/400"))
                .andExpect(model().attribute("message", "categoryId 格式非法"));
    }

    @Test
    @DisplayName("分类不可用统一返回 404 状态与 error/404 视图，并携带提示")
    void notFound_mapsTo404Page() throws Exception {
        mockMvc.perform(get("/test/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"))
                .andExpect(model().attribute("message", "分类不可用"));
    }

    @Test
    @DisplayName("权限不足或表单防护失败统一返回 403 状态与 error/403 视图，并携带提示")
    void forbidden_mapsTo403Page() throws Exception {
        mockMvc.perform(get("/test/forbidden"))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error/403"))
                .andExpect(model().attribute("message", "表单校验失败，请刷新页面后重试"));
    }

    /** 测试用页面控制器：只抛出被测异常，不承载业务。 */
    @Controller
    static class TestPageController {

        @GetMapping("/test/bad-request")
        String badRequest() {
            throw new BadRequestException("categoryId 格式非法");
        }

        @GetMapping("/test/not-found")
        String notFound() {
            throw new NotFoundException("分类不可用");
        }

        @GetMapping("/test/forbidden")
        String forbidden() {
            throw new ForbiddenException("表单校验失败，请刷新页面后重试");
        }
    }
}
