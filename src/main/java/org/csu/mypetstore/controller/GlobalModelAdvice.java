package org.csu.mypetstore.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.csu.mypetstore.dto.LoginUser;
import org.csu.mypetstore.security.CsrfTokenManager;
import org.csu.mypetstore.security.SessionKeys;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * 所有页面共享的模型属性：当前登录用户与 CSRF 令牌。
 * 模板据此渲染登录态导航与表单隐藏域，不直接读取会话。
 */
@ControllerAdvice
public class GlobalModelAdvice {

    private final CsrfTokenManager csrfTokenManager;

    public GlobalModelAdvice(CsrfTokenManager csrfTokenManager) {
        this.csrfTokenManager = csrfTokenManager;
    }

    /**
     * 当前登录用户：优先取登录拦截器复核后的请求属性，其次取会话中的最小身份。
     *
     * @param request 当前请求
     * @return 未登录时为 null
     */
    @ModelAttribute("currentUser")
    public LoginUser currentUser(HttpServletRequest request) {
        Object refreshed = request.getAttribute(SessionKeys.CURRENT_USER_ATTRIBUTE);
        if (refreshed instanceof LoginUser loginUser) {
            return loginUser;
        }
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object stored = session.getAttribute(SessionKeys.LOGIN_USER);
        return stored instanceof LoginUser loginUser ? loginUser : null;
    }

    /**
     * 当前会话的 CSRF 令牌，没有会话时创建会话并生成令牌。
     *
     * @param request 当前请求
     * @return 会话级令牌
     */
    @ModelAttribute(CsrfTokenManager.PARAMETER_NAME)
    public String csrfToken(HttpServletRequest request) {
        return csrfTokenManager.getOrCreateToken(request.getSession(true));
    }
}
