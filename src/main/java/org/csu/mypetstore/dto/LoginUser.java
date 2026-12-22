package org.csu.mypetstore.dto;

/**
 * 登录会话中的最小用户身份，不包含密码散列、角色或状态。
 * 角色与状态在每次受保护请求时重新查询确认，不信任会话或表单中的自报值。
 *
 * @param id          store_user.id
 * @param username    登录名
 * @param displayName 显示名称
 */
public record LoginUser(
        Long id,
        String username,
        String displayName
) {
}
