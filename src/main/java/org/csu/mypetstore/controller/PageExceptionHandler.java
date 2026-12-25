package org.csu.mypetstore.controller;

import org.csu.mypetstore.exception.BadRequestException;
import org.csu.mypetstore.exception.ForbiddenException;
import org.csu.mypetstore.exception.NotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * 页面层统一异常出口：把业务异常翻译成对应的 HTTP 状态与自定义错误页面。
 * 参数校验失败返回 400，资源不存在或不可用返回 404，
 * 权限不足或表单防护校验失败返回 403；
 * 提示文案沿用异常自带信息，由模板转义后展示。
 * 未被方法捕获的 4xx（如未映射路径）仍由 Spring Boot 默认错误处理
 * 解析到 templates/error/{状态码}.html，与本类共用同一套页面。
 */
@ControllerAdvice
public class PageExceptionHandler {

    /**
     * 请求参数不合法：返回 400 页面。
     *
     * @param exception 参数校验异常，message 为可直接展示的提示
     * @param model     视图模型，放入 message
     * @return 视图名 error/400
     */
    @ExceptionHandler(BadRequestException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String handleBadRequest(BadRequestException exception, Model model) {
        model.addAttribute("message", exception.getMessage());
        return "error/400";
    }

    @ExceptionHandler(ForbiddenException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String handleForbidden(ForbiddenException exception, Model model) {
        model.addAttribute("message", exception.getMessage());
        return "error/403";
    }

    /**
     * 资源不存在或不可用：返回 404 页面，例如分类 id 不存在时的「分类不可用」。
     *
     * @param exception 资源不可用异常，message 为可直接展示的提示
     * @param model     视图模型，放入 message
     * @return 视图名 error/404
     */
    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleNotFound(NotFoundException exception, Model model) {
        model.addAttribute("message", exception.getMessage());
        return "error/404";
    }
}
