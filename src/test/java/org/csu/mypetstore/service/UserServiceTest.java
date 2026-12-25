package org.csu.mypetstore.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.csu.mypetstore.dto.LoginUser;
import org.csu.mypetstore.dto.SignonParams;
import org.csu.mypetstore.dto.UserReadResult;
import org.csu.mypetstore.entity.User;
import org.csu.mypetstore.mapper.UserMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * UserService 纯单元测试：Mockito 模拟 UserMapper，不启动 Spring/Web，不连数据库。
 */
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final String RAW_PASSWORD = "correct-horse";

    @Mock
    private UserMapper userMapper;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

    private UserService userService;

    /**
     * LambdaQueryWrapper 在 select/eq 构造时会立即解析方法引用为列名，需要实体元数据。
     * 这里只在测试内补这一步初始化，不触发完整应用上下文。
     */
    @BeforeAll
    static void initEntityMetadata() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, User.class);
    }

    @BeforeEach
    void setUp() {
        userService = new UserService(userMapper, passwordEncoder);
    }

    private User sampleUser() {
        User user = new User();
        user.setId(1L);
        user.setUsername("alice");
        user.setDisplayName("林同学");
        user.setRole("CUSTOMER");
        user.setStatus("ENABLED");
        user.setPasswordHash(passwordEncoder.encode(RAW_PASSWORD));
        return user;
    }

    @Test
    @DisplayName("查到用户时正确转换为 UserReadResult，且不泄漏 passwordHash")
    void findByUsername_whenFound_convertsToReadResult() {
        when(userMapper.selectOne(any())).thenReturn(sampleUser());

        Optional<UserReadResult> result = userService.findByUsername("alice");

        assertThat(result).isPresent();
        UserReadResult read = result.get();
        assertThat(read.id()).isEqualTo(1L);
        assertThat(read.username()).isEqualTo("alice");
        assertThat(read.displayName()).isEqualTo("林同学");
        assertThat(read.role()).isEqualTo("CUSTOMER");
        assertThat(read.status()).isEqualTo("ENABLED");
    }

    @Test
    @DisplayName("查不到用户时返回空 Optional")
    void findByUsername_whenNotFound_returnsEmptyOptional() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        Optional<UserReadResult> result = userService.findByUsername("ghost");

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Mapper 抛 DataAccessResourceFailureException 时原样向上抛出同一异常")
    void findByUsername_whenMapperThrows_propagatesSameException() {
        DataAccessResourceFailureException failure =
                new DataAccessResourceFailureException("db unreachable");
        when(userMapper.selectOne(any(Wrapper.class))).thenThrow(failure);

        assertThatThrownBy(() -> userService.findByUsername("alice"))
                .isSameAs(failure);
    }

    private User userWith(String role, String status) {
        User user = sampleUser();
        user.setRole(role);
        user.setStatus(status);
        return user;
    }

    @Test
    @DisplayName("启用 CUSTOMER 且密码正确时认证成功，返回不含散列的最小身份")
    void authenticate_validCustomer_returnsLoginUser() {
        when(userMapper.selectOne(any())).thenReturn(sampleUser());

        Optional<LoginUser> result =
                userService.authenticate(SignonParams.parse(" alice ", RAW_PASSWORD));

        assertThat(result).contains(new LoginUser(1L, "alice", "林同学"));
    }

    @Test
    @DisplayName("密码错误时认证失败")
    void authenticate_wrongPassword_returnsEmpty() {
        when(userMapper.selectOne(any())).thenReturn(sampleUser());

        assertThat(userService.authenticate(SignonParams.parse("alice", "wrong-password"))).isEmpty();
    }

    @Test
    @DisplayName("禁用账号密码正确也认证失败")
    void authenticate_disabledCustomer_returnsEmpty() {
        when(userMapper.selectOne(any())).thenReturn(userWith("CUSTOMER", "DISABLED"));

        assertThat(userService.authenticate(SignonParams.parse("alice", RAW_PASSWORD))).isEmpty();
    }

    @Test
    @DisplayName("管理员账号不能通过用户端认证")
    void authenticate_adminRole_returnsEmpty() {
        when(userMapper.selectOne(any())).thenReturn(userWith("ADMIN", "ENABLED"));

        assertThat(userService.authenticate(SignonParams.parse("admin", RAW_PASSWORD))).isEmpty();
    }

    @Test
    @DisplayName("账号不存在时认证失败")
    void authenticate_unknownUser_returnsEmpty() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        assertThat(userService.authenticate(SignonParams.parse("ghost", RAW_PASSWORD))).isEmpty();
    }

    @Test
    @DisplayName("密码散列为空时认证失败")
    void authenticate_missingPasswordHash_returnsEmpty() {
        User user = sampleUser();
        user.setPasswordHash(null);
        when(userMapper.selectOne(any())).thenReturn(user);

        assertThat(userService.authenticate(SignonParams.parse("alice", RAW_PASSWORD))).isEmpty();
    }

    @Test
    @DisplayName("认证时 Mapper 异常原样向上抛出")
    void authenticate_whenMapperThrows_propagatesSameException() {
        DataAccessResourceFailureException failure =
                new DataAccessResourceFailureException("db unreachable");
        when(userMapper.selectOne(any(Wrapper.class))).thenThrow(failure);

        assertThatThrownBy(() -> userService.authenticate(SignonParams.parse("alice", RAW_PASSWORD)))
                .isSameAs(failure);
    }

    @Test
    @DisplayName("启用 CUSTOMER 的身份复核通过并返回最小身份")
    void findActiveCustomer_activeCustomer_returnsLoginUser() {
        when(userMapper.selectOne(any())).thenReturn(sampleUser());

        Optional<LoginUser> result = userService.findActiveCustomer(1L);

        assertThat(result).contains(new LoginUser(1L, "alice", "林同学"));
    }

    @Test
    @DisplayName("禁用账号的身份复核失败")
    void findActiveCustomer_disabledCustomer_returnsEmpty() {
        when(userMapper.selectOne(any())).thenReturn(userWith("CUSTOMER", "DISABLED"));

        assertThat(userService.findActiveCustomer(1L)).isEmpty();
    }

    @Test
    @DisplayName("管理员角色的身份复核失败")
    void findActiveCustomer_adminRole_returnsEmpty() {
        when(userMapper.selectOne(any())).thenReturn(userWith("ADMIN", "ENABLED"));

        assertThat(userService.findActiveCustomer(1L)).isEmpty();
    }

    @Test
    @DisplayName("账号不存在时身份复核失败")
    void findActiveCustomer_unknownUser_returnsEmpty() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        assertThat(userService.findActiveCustomer(1L)).isEmpty();
    }

    @Test
    @DisplayName("身份 id 为空时复核失败")
    void findActiveCustomer_nullId_returnsEmpty() {
        assertThat(userService.findActiveCustomer(null)).isEmpty();
    }

    @Test
    @DisplayName("身份复核时 Mapper 异常原样向上抛出")
    void findActiveCustomer_whenMapperThrows_propagatesSameException() {
        DataAccessResourceFailureException failure =
                new DataAccessResourceFailureException("db unreachable");
        when(userMapper.selectOne(any(Wrapper.class))).thenThrow(failure);

        assertThatThrownBy(() -> userService.findActiveCustomer(1L))
                .isSameAs(failure);
    }
}
