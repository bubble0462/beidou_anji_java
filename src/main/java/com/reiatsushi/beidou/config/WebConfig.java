package com.reiatsushi.beidou.config;

import com.reiatsushi.beidou.interceptor.LoginInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Autowired
    private LoginInterceptor loginInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginInterceptor)
                .addPathPatterns("/**") // 1. 拦截所有接口
                .excludePathPatterns(   // 2. 排除以下接口 (白名单)
                        "/user/login",       // 登录接口不能拦，否则死循环
                        "/location/upload"   // 设备上报位置也不能拦 (嵌入式设备通常没法存Token)
                );
    }
}
