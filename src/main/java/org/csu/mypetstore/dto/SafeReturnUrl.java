package org.csu.mypetstore.dto;

/**
 * 登录成功后的站内返回地址。
 *
 * <p>只接受站内相对路径（如 {@code /product?id=1}）；外部地址、协议相对地址、
 * 含反斜杠或控制字符的地址，以及指向登录/退出路由的地址，一律回退到首页。</p>
 *
 * @param path 校验后的站内路径，非法或缺失时为 {@value #DEFAULT_PATH}
 */
public record SafeReturnUrl(String path) {

    public static final String DEFAULT_PATH = "/main";

    public static SafeReturnUrl parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return new SafeReturnUrl(DEFAULT_PATH);
        }
        String candidate = raw.strip();
        if (!isSafe(candidate)) {
            return new SafeReturnUrl(DEFAULT_PATH);
        }
        return new SafeReturnUrl(candidate);
    }

    private static boolean isSafe(String candidate) {
        if (!candidate.startsWith("/") || candidate.startsWith("//")) {
            return false;
        }
        for (int i = 0; i < candidate.length(); i++) {
            char c = candidate.charAt(i);
            if (c <= 0x20 || c == 0x7f || c == '\\') {
                return false;
            }
        }
        int end = candidate.length();
        int queryIndex = candidate.indexOf('?');
        if (queryIndex >= 0) {
            end = queryIndex;
        }
        int fragmentIndex = candidate.indexOf('#');
        if (fragmentIndex >= 0 && fragmentIndex < end) {
            end = fragmentIndex;
        }
        String pathOnly = candidate.substring(0, end);
        return !pathOnly.equals("/signon") && !pathOnly.equals("/logout");
    }
}
