package com.reiatsushi.beidou.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class JwtUtils {

    // 密钥 (随便写，类似于保险柜密码，别告诉别人)
    private static final String SECRET_KEY = "beidou_secret_key_8888";
    // 过期时间 (这里设为 24小时)
    private static final long EXPIRATION = 1000 * 60 * 60 * 24;

    /**
     * 生成令牌 (登录成功后调用)
     * @param username 用户名
     * @return String 乱码一样的字符串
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
     * @return Claims 里面包含了用户名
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