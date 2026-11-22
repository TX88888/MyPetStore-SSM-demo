package org.csu.mypetstore.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.csu.mypetstore.dto.UserReadResult;
import org.csu.mypetstore.entity.User;
import org.csu.mypetstore.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * 用户读取业务：按登录名取回可展示的用户信息。
 */
@Service
public class UserService {

    private final UserMapper userMapper;

    public UserService(UserMapper userMapper) {
        this.userMapper = userMapper;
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
     * 只搬运展示字段，避免调用方拿到 passwordHash。
     */
    private UserReadResult toReadResult(User user) {
        return new UserReadResult(user.getId(), user.getUsername(), user.getDisplayName(),
                user.getRole(), user.getStatus());
    }
}
