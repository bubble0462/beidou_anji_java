package com.reiatsushi.beidou.config;

import com.reiatsushi.beidou.utils.JwtUtils;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * JWT 配置初始化
 * 从 application.yml / 环境变量读取密钥和过期时间
 */
@Configuration
public class JwtConfig {

    @Value("${jwt.secret:beidou_secret_key_8888}")
    private String secretKey;

    @Value("${jwt.expiration:86400000}")
    private long expiration;

    @PostConstruct
    public void init() {
        JwtUtils.setSecretKey(secretKey);
        JwtUtils.setExpiration(expiration);
    }
}
