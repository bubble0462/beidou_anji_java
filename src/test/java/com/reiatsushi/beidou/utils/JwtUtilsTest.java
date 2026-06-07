package com.reiatsushi.beidou.utils;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * JwtUtils 单元测试
 */
class JwtUtilsTest {

    private static final String TEST_SECRET = "test_secret_key_for_jwt_2024_";
    private static final long TEST_EXPIRATION = 3600000; // 1小时

    @BeforeEach
    void setUp() {
        JwtUtils.setSecretKey(TEST_SECRET);
        JwtUtils.setExpiration(TEST_EXPIRATION);
    }

    @Test
    void testGenerateAndParseToken() {
        String userId = "123";
        String token = JwtUtils.generateToken(userId);

        assertNotNull(token);
        assertTrue(token.startsWith("eyJ")); // JWT 标准前缀

        Claims claims = JwtUtils.parseToken(token);
        assertNotNull(claims);
        assertEquals(userId, claims.getSubject());
    }

    @Test
    void testParseInvalidToken() {
        assertNull(JwtUtils.parseToken("invalid_token"));
    }

    @Test
    void testTokenExpiration() {
        // 设置极短的过期时间（1毫秒）
        JwtUtils.setExpiration(1);
        String token = JwtUtils.generateToken("123");

        // 等待令牌过期
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // 过期令牌应返回 null
        assertNull(JwtUtils.parseToken(token));
    }
}
