package org.csu.mypetstore.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.csu.mypetstore.exception.ForbiddenException;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Set;

/**
 * 写请求的 CSRF 防护：POST、PUT、DELETE、PATCH 必须提交与会话一致的令牌。
 * 校验失败抛出 ForbiddenException，由页面异常处理器统一渲染 403 页面。
 */
@Component
public class CsrfInterceptor implements HandlerInterceptor {

    /** 校验失败的统一提示，不暴露令牌细节。 */
    public static final String FAILURE_MESSAGE = "表单校验失败，请刷新页面后重试";

    private static final Set<String> PROTECTED_METHODS = Set.of("POST", "PUT", "DELETE", "PATCH");

    private final CsrfTokenManager csrfTokenManager;

    public CsrfInterceptor(CsrfTokenManager csrfTokenManager) {
        this.csrfTokenManager = csrfTokenManager;
    }

    /**
     * 安全方法直接放行；写方法校验表单隐藏域与会话中的令牌是否一致。
     *
     * @param request  当前请求
     * @param response 当前响应
     * @param handler  目标处理器
     * @return 放行时返回 true
     * @throws ForbiddenException 令牌缺失、不匹配或会话无效时抛出
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!PROTECTED_METHODS.contains(request.getMethod())) {
            return true;
        }
        HttpSession session = request.getSession(false);
        String submitted = request.getParameter(CsrfTokenManager.PARAMETER_NAME);
        if (!csrfTokenManager.isValid(session, submitted)) {
            throw new ForbiddenException(FAILURE_MESSAGE);
        }
        return true;
    }
}
