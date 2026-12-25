package org.csu.mypetstore.security;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * 会话级 CSRF 令牌的生成与校验。
 * 令牌只保存在服务端会话中，页面通过隐藏域回传，比对使用常量时间算法。
 */
@Component
public class CsrfTokenManager {

    /** 表单隐藏域与模型属性共用的参数名。 */
    public static final String PARAMETER_NAME = "_csrf";

    private static final int TOKEN_BYTES = 32;

    private final SecureRandom random = new SecureRandom();

    /**
     * 读取会话中已有的令牌，不存在时生成新令牌。
     *
     * @param session 当前会话
     * @return 会话级令牌
     */
    public String getOrCreateToken(HttpSession session) {
        Object existing = session.getAttribute(SessionKeys.CSRF_TOKEN);
        if (existing instanceof String token && !token.isEmpty()) {
            return token;
        }
        return renewToken(session);
    }

    /**
     * 生成新令牌并覆盖会话中的旧令牌，用于会话标识更新后刷新。
     *
     * @param session 当前会话
     * @return 新令牌
     */
    public String renewToken(HttpSession session) {
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        session.setAttribute(SessionKeys.CSRF_TOKEN, token);
        return token;
    }

    /**
     * 校验提交的令牌与会话中的令牌是否一致。
     *
     * @param session   当前会话，可为 null
     * @param submitted 表单提交的令牌，可为 null
     * @return 完全一致时返回 true
     */
    public boolean isValid(HttpSession session, String submitted) {
        if (session == null || submitted == null || submitted.isEmpty()) {
            return false;
        }
        Object expected = session.getAttribute(SessionKeys.CSRF_TOKEN);
        if (!(expected instanceof String expectedToken) || expectedToken.isEmpty()) {
            return false;
        }
        return MessageDigest.isEqual(
                expectedToken.getBytes(StandardCharsets.UTF_8),
                submitted.getBytes(StandardCharsets.UTF_8));
    }
}
