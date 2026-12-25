package org.csu.mypetstore.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.csu.mypetstore.dto.LoginUser;
import org.csu.mypetstore.dto.SignonParams;
import org.csu.mypetstore.dto.UserReadResult;
import org.csu.mypetstore.entity.User;
import org.csu.mypetstore.mapper.UserMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * 用户业务：展示信息读取、登录认证与受保护请求的身份复核。
 */
@Service
public class UserService {

    private static final String ROLE_CUSTOMER = "CUSTOMER";

    private static final String STATUS_ENABLED = "ENABLED";

    private final UserMapper userMapper;

    private final PasswordEncoder passwordEncoder;

    public UserService(UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * 按登录名查询用户展示信息。
     * username 列使用 utf8mb4_0900_ai_ci 排序规则，等值比较本身不区分大小写；
     * uk_user_username 保证最多命中一行。
     *
     * @param username 登录名
     * @return 命中时返回五个展示字段，未命中时为空 Optional
     */
    public Optional<UserReadResult> findByUsername(String username) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(User::getId, User::getUsername, User::getDisplayName, User::getRole, User::getStatus)
                .eq(User::getUsername, username);

        return Optional.ofNullable(userMapper.selectOne(wrapper)).map(this::toReadResult);
    }

    /**
     * 校验用户端登录：密码匹配且角色为 CUSTOMER、状态为 ENABLED 时返回最小身份。
     * 错误密码、禁用、管理员角色与账号不存在统一返回空，由页面层输出同一失败提示；
     * 密码散列只在本方法内参与校验，不进入返回值。
     *
     * @param params 已校验的登录表单参数
     * @return 通过时返回最小身份，否则为空 Optional
     */
    public Optional<LoginUser> authenticate(SignonParams params) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(User::getId, User::getUsername, User::getPasswordHash, User::getDisplayName,
                        User::getRole, User::getStatus)
                .eq(User::getUsername, params.username());

        User user = userMapper.selectOne(wrapper);
        if (user == null || user.getPasswordHash() == null
                || !passwordEncoder.matches(params.password(), user.getPasswordHash())) {
            return Optional.empty();
        }
        if (!isActiveCustomer(user)) {
            return Optional.empty();
        }
        return Optional.of(toLoginUser(user));
    }

    /**
     * 复核指定用户当前是否仍为启用状态的普通用户，供每次受保护请求检查。
     * 角色与状态以数据库最新值为准，不信任会话中保存的身份。
     *
     * @param id store_user.id
     * @return 仍可访问时返回最小身份，否则为空 Optional
     */
    public Optional<LoginUser> findActiveCustomer(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(User::getId, User::getUsername, User::getDisplayName, User::getRole, User::getStatus)
                .eq(User::getId, id);

        User user = userMapper.selectOne(wrapper);
        if (user == null || !isActiveCustomer(user)) {
            return Optional.empty();
        }
        return Optional.of(toLoginUser(user));
    }

    private boolean isActiveCustomer(User user) {
        return ROLE_CUSTOMER.equals(user.getRole()) && STATUS_ENABLED.equals(user.getStatus());
    }

    private LoginUser toLoginUser(User user) {
        return new LoginUser(user.getId(), user.getUsername(), user.getDisplayName());
    }

    /**
     * 只搬运展示字段，避免调用方拿到 passwordHash。
     */
    private UserReadResult toReadResult(User user) {
        return new UserReadResult(user.getId(), user.getUsername(), user.getDisplayName(),
                user.getRole(), user.getStatus());
    }
}
