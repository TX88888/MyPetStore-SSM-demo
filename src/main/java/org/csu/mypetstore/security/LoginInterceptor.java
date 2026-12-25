package org.csu.mypetstore.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.csu.mypetstore.dto.LoginUser;
import org.csu.mypetstore.service.UserService;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * 受保护入口的登录检查：会话须有最小身份，且每次请求按数据库最新角色与状态复核。
 * 游客或复核失败时统一重定向登录页；GET 请求携带原始站内地址作为 return，
 * 非 GET 请求不携带 return，避免登录后重放写操作。
 */
@Component
public class LoginInterceptor implements HandlerInterceptor {

    private final UserService userService;

    public LoginInterceptor(UserService userService) {
        this.userService = userService;
    }

    /**
     * 检查登录身份并复核账号是否仍可用。
     *
     * @param request  当前请求
     * @param response 当前响应
     * @param handler  目标处理器
     * @return 放行时返回 true；未登录或账号不可用时清理会话并重定向登录页，返回 false
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        HttpSession session = request.getSession(false);
        LoginUser stored = null;
        if (session != null && session.getAttribute(SessionKeys.LOGIN_USER) instanceof LoginUser loginUser) {
            stored = loginUser;
        }
        if (stored == null) {
            response.sendRedirect(signonRedirect(request));
            return false;
        }

        Optional<LoginUser> refreshed = userService.findActiveCustomer(stored.id());
        if (refreshed.isEmpty()) {
            session.invalidate();
            response.sendRedirect(signonRedirect(request));
            return false;
        }

        request.setAttribute(SessionKeys.CURRENT_USER_ATTRIBUTE, refreshed.get());
        return true;
    }

    /** 登录页重定向地址：GET 附带编码后的原始路径与查询串，其他方法只回登录页。 */
    private String signonRedirect(HttpServletRequest request) {
        if (!"GET".equals(request.getMethod())) {
            return "/signon";
        }
        String original = originalLocation(request);
        return "/signon?return=" + URLEncoder.encode(original, StandardCharsets.UTF_8);
    }

    /** 原始站内位置：去掉上下文路径，保留查询串。 */
    private String originalLocation(HttpServletRequest request) {
        String path = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && path.startsWith(contextPath)) {
            path = path.substring(contextPath.length());
        }
        String query = request.getQueryString();
        return query == null || query.isEmpty() ? path : path + "?" + query;
    }
}
