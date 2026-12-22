package org.csu.mypetstore.dto;

import org.csu.mypetstore.exception.BadRequestException;

/**
 * 登录表单参数：用户名去除首尾空白，密码保持原样。
 *
 * <p>用户名必填且不超过 50 个字符；密码必填，不去除两端或内部空格，
 * 也不得出现在日志与页面响应中。</p>
 *
 * @param username 规范化后的用户名
 * @param password 原始密码
 */
public record SignonParams(String username, String password) {

    public static final int MAX_USERNAME_LENGTH = 50;

    /**
     * 解析并校验登录表单参数。
     *
     * @param rawUsername 原始用户名，可为 null
     * @param rawPassword 原始密码，可为 null
     * @return 校验后的登录参数
     * @throws BadRequestException 用户名或密码为空，或用户名超过 50 个字符
     */
    public static SignonParams parse(String rawUsername, String rawPassword) {
        return new SignonParams(parseUsername(rawUsername), parsePassword(rawPassword));
    }

    private static String parseUsername(String raw) {
        String trimmed = raw == null ? "" : raw.strip();
        if (trimmed.isEmpty()) {
            throw new BadRequestException("用户名不能为空");
        }
        if (trimmed.codePointCount(0, trimmed.length()) > MAX_USERNAME_LENGTH) {
            throw new BadRequestException("用户名最长 50 字符");
        }
        return trimmed;
    }

    private static String parsePassword(String raw) {
        if (raw == null || raw.isEmpty()) {
            throw new BadRequestException("密码不能为空");
        }
        return raw;
    }

    /** 避免日志或异常信息输出密码。 */
    @Override
    public String toString() {
        return "SignonParams[username=" + username + ", password=***]";
    }
}
