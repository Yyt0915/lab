package com.rsp.service;

import com.rsp.common.ApiException;
import com.rsp.common.Err;
import com.rsp.common.JwtUtil;
import com.rsp.entity.User;
import com.rsp.mapper.ClassGroupMapper;
import com.rsp.mapper.PermissionMapper;
import com.rsp.mapper.UserMapper;
import com.rsp.mapper.UserRoleMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 登录链路单元测试：成功、密码错误、账号禁用、账号锁定。
 * 全部用 Mock，不依赖 MySQL。
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserMapper userMapper;
    @Mock
    private UserRoleMapper userRoleMapper;
    @Mock
    private PermissionMapper permissionMapper;
    @Mock
    private ClassGroupMapper classGroupMapper;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);

    private AuthService authService;

    @BeforeEach
    void setUp() {
        JwtUtil jwt = new JwtUtil("unit-test-secret-key-0123456789abcdef0123456789", 7200);
        authService = new AuthService(userMapper, userRoleMapper, permissionMapper,
                classGroupMapper, encoder, jwt);
    }

    private User user(String rawPassword, int status) {
        User u = new User();
        u.setUserId(3L);
        u.setUsername("player");
        u.setNickname("玩家");
        u.setPasswordHash(encoder.encode(rawPassword));
        u.setStatus(status);
        u.setLoginFailCount(0);
        return u;
    }

    @Test
    @DisplayName("密码正确时返回 token 与权限")
    void loginSuccess() {
        when(userMapper.selectOne(any())).thenReturn(user("Player@2026", 0));
        when(userRoleMapper.roleCodes(3L)).thenReturn(List.of("PLAYER"));
        when(permissionMapper.permCodes(3L)).thenReturn(List.of("story:view", "level:play"));

        Object result = authService.login("player", "Player@2026");

        @SuppressWarnings("unchecked")
        Map<String, Object> body = (Map<String, Object>) result;
        assertNotNull(body.get("token"), "登录成功必须返回 token");
        assertNotNull(body.get("user"), "登录成功必须返回用户信息");
    }

    @Test
    @DisplayName("密码错误返回 40101")
    void loginWrongPassword() {
        when(userMapper.selectOne(any())).thenReturn(user("Player@2026", 0));

        ApiException ex = assertThrows(ApiException.class,
                () -> authService.login("player", "wrong-password"));
        assertEquals(Err.UNAUTH, ex.err);
    }

    @Test
    @DisplayName("账号被禁用返回 40303")
    void loginDisabled() {
        when(userMapper.selectOne(any())).thenReturn(user("Player@2026", 1));

        ApiException ex = assertThrows(ApiException.class,
                () -> authService.login("player", "Player@2026"));
        assertEquals(Err.DISABLED, ex.err);
    }

    @Test
    @DisplayName("账号锁定中返回 42901")
    void loginLocked() {
        User u = user("Player@2026", 0);
        u.setLockUntil(LocalDateTime.now(ZoneOffset.UTC).plusMinutes(10));
        when(userMapper.selectOne(any())).thenReturn(u);

        ApiException ex = assertThrows(ApiException.class,
                () -> authService.login("player", "Player@2026"));
        assertEquals(Err.TOOMANY, ex.err);
    }

    @Test
    @DisplayName("用户不存在时也返回 40101，不暴露账号是否存在")
    void loginUserNotFound() {
        when(userMapper.selectOne(any())).thenReturn(null);

        ApiException ex = assertThrows(ApiException.class,
                () -> authService.login("nobody", "whatever"));
        assertEquals(Err.UNAUTH, ex.err);
    }
}
