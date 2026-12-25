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
}
