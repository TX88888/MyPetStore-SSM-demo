package org.csu.mypetstore.dto;

/**
 * 用户读取结果：只包含展示需要的字段，不含密码散列等敏感数据。
 *
 * @param id           store_user.id
 * @param username     登录名
 * @param displayName  显示名称
 * @param role         CUSTOMER 或 ADMIN
 * @param status       ENABLED 或 DISABLED
 */
public record UserReadResult(
        Long id,
        String username,
        String displayName,
        String role,
        String status
) {
}
