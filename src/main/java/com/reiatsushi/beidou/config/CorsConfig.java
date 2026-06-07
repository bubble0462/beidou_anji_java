package com.reiatsushi.beidou.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig implements WebMvcConfigurer {
    // ==========================================
    // 🌟 核心修复：配置全局跨域 (CORS) 🌟
    // ==========================================
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**") // 允许跨域的路径，/** 表示所有路径
                .allowedOriginPatterns("*") // 允许的源，* 表示任何域名都可以，生产环境建议写死前端域名
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS") // 允许的方法，极其关键：必须包含 OPTIONS！
                .allowedHeaders("*") // 允许的请求头
                .allowCredentials(true) // 是否允许携带 Cookie/Token 等凭证
                .maxAge(3600); // 跨域允许时间，3600秒内不需要再发 OPTIONS 预检请求
    }
}
