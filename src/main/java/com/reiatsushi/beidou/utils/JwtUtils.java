package com.reiatsushi.beidou.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class JwtUtils {

    // 默认密钥（会被 JwtConfig 覆盖）
    private static String SECRET_KEY = "beidou_secret_key_8888";
    // 默认过期时间 24小时（会被 JwtConfig 覆盖）
    private static long EXPIRATION = 1000 * 60 * 60 * 24;

    /**
     * 设置密钥（由 JwtConfig 在启动时调用）
     */
    public static void setSecretKey(String secretKey) {
        if (secretKey != null && !secretKey.isBlank()) {
            SECRET_KEY = secretKey;
        }
    }

    /**
     * 设置过期时间（由 JwtConfig 在启动时调用）
     */
    public static void setExpiration(long expiration) {
        if (expiration > 0) {
            EXPIRATION = expiration;
        }
    }

    /**
     * 生成令牌 (登录成功后调用)
     * @param username 用户名
     * @return String JWT token
     */
    public static String generateToken(String username) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("username", username);

        return Jwts.builder()
                .setClaims(claims)
                .setExpiration(new Date(System.currentTimeMillis() + EXPIRATION))
                .signWith(SignatureAlgorithm.HS256, SECRET_KEY)
                .compact();
    }

    /**
     * 解析令牌 (拦截器里调用)
     * @param token 前端传来的字符串
     * @return Claims 里面包含了用户名，解析失败返回 null
     */
    public static Claims parseToken(String token) {
        try {
            return Jwts.parser()
                    .setSigningKey(SECRET_KEY)
                    .parseClaimsJws(token)
                    .getBody();
        } catch (Exception e) {
            return null; // 解析失败，说明令牌是伪造的或过期的
        }
    }
}
