package org.csu.mypetstore.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.csu.mypetstore.dto.LoginUser;
import org.csu.mypetstore.dto.SafeReturnUrl;
import org.csu.mypetstore.dto.SignonParams;
import org.csu.mypetstore.security.CsrfTokenManager;
import org.csu.mypetstore.security.SessionKeys;
import org.csu.mypetstore.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Optional;

/**
 * 用户模块页面控制器：登录表单、登录提交与退出。
 * 本控制器只做参数接收、DTO 校验、会话写入与视图/重定向选择；
 * 密码散列比对、角色与状态检查由 UserService 负责，CSRF 校验由拦截器负责。
 */
@Controller
public class UserController {

    /** 登录失败统一文案：不区分账号不存在、密码错误、禁用或角色不符。 */
    static final String LOGIN_FAILED_MESSAGE = "账号或密码错误，或账号不可用";

    private final UserService userService;

    private final CsrfTokenManager csrfTokenManager;

    public UserController(UserService userService, CsrfTokenManager csrfTokenManager) {
        this.userService = userService;
        this.csrfTokenManager = csrfTokenManager;
    }

    /**
     * 登录页：校验返回地址后渲染 SignonForm；已登录时直接回到合法返回页。
     *
     * @param rawReturn 登录成功后的站内返回地址，可为空
     * @param request   当前请求，用于判断是否已登录
     * @param model     视图模型，放入 returnUrl
     * @return 视图名 SignonForm，或重定向到安全返回地址
     */
    @GetMapping("/signon")
    public String signonForm(@RequestParam(name = "return", required = false) String rawReturn,
                             HttpServletRequest request,
                             Model model) {
        String returnUrl = SafeReturnUrl.parse(rawReturn).path();
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(SessionKeys.LOGIN_USER) instanceof LoginUser) {
            return "redirect:" + returnUrl;
        }
        model.addAttribute("returnUrl", returnUrl);
        return "SignonForm";
    }

    /**
     * 提交登录：成功时更换会话标识并写入最小身份，重定向到站内返回页；
     * 失败时回渲登录页，保留用户名与合法返回地址，显示统一失败文案，密码不回显。
     *
     * @param username  用户名，可为空由 DTO 校验
     * @param password  密码，可为空由 DTO 校验
     * @param rawReturn 登录成功后的站内返回地址，可为空
     * @param request   当前请求，用于更换会话标识
     * @param model     视图模型，失败时放入 error、username、returnUrl
     * @return 成功时重定向到安全返回地址，失败时返回视图名 SignonForm
     */
    @PostMapping("/signon")
    public String signon(@RequestParam(required = false) String username,
                         @RequestParam(required = false) String password,
                         @RequestParam(name = "return", required = false) String rawReturn,
                         HttpServletRequest request,
                         Model model) {
        SignonParams params = SignonParams.parse(username, password);
        String returnUrl = SafeReturnUrl.parse(rawReturn).path();

        Optional<LoginUser> authenticated = userService.authenticate(params);
        if (authenticated.isEmpty()) {
            model.addAttribute("error", LOGIN_FAILED_MESSAGE);
            model.addAttribute("username", params.username());
            model.addAttribute("returnUrl", returnUrl);
            return "SignonForm";
        }

        // 防会话固定：更换会话标识并刷新 CSRF 令牌，再写入最小身份
        HttpSession session = request.getSession(true);
        request.changeSessionId();
        session.setAttribute(SessionKeys.LOGIN_USER, authenticated.get());
        csrfTokenManager.renewToken(session);
        return "redirect:" + returnUrl;
    }

    /**
     * 退出登录：使本端会话及其中临时状态失效，返回公开首页；未登录时回到登录页。
     *
     * @param request 当前请求
     * @return 重定向到 /main 或 /signon
     */
    @PostMapping("/logout")
    public String logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || !(session.getAttribute(SessionKeys.LOGIN_USER) instanceof LoginUser)) {
            return "redirect:/signon";
        }
        session.invalidate();
        return "redirect:/main";
    }
}
