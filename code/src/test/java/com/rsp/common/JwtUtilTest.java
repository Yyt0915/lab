package com.rsp.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * JWT 生成与解析的单元测试（纯逻辑，不依赖 Spring 和数据库）。
 */
class JwtUtilTest {

    private final JwtUtil jwt = new JwtUtil(
            "unit-test-secret-key-0123456789abcdef0123456789", 3600);

    @Test
    void 生成的令牌可以被解析回用户ID() {
        String token = jwt.create(42L);
        assertEquals(42L, jwt.parse(token));
    }

    @Test
    void 伪造的令牌解析失败() {
        assertThrows(Exception.class, () -> jwt.parse("abc.def.ghi"));
    }

    @Test
    void 有效期返回配置值() {
        assertEquals(3600L, jwt.ttl());
    }
}
