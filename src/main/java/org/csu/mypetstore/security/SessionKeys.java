package org.csu.mypetstore.security;

/**
 * 用户端会话与请求属性键。
 * 会话只保存登录身份与 CSRF 令牌，角色与状态不在会话中缓存。
 */
public final class SessionKeys {

    /** 会话中的登录身份（LoginUser）。 */
    public static final String LOGIN_USER = "PETSTORE_LOGIN_USER";

    /** 会话中的 CSRF 令牌。 */
    public static final String CSRF_TOKEN = "PETSTORE_CSRF_TOKEN";

    /** 本次请求经数据库复核后的当前用户，由登录拦截器写入。 */
    public static final String CURRENT_USER_ATTRIBUTE = "PETSTORE_CURRENT_USER";

    private SessionKeys() {
    }
}
