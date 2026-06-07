package com.reiatsushi.beidou.interceptor;

import com.reiatsushi.beidou.utils.JwtUtils;
import io.jsonwebtoken.Claims;
import io.micrometer.common.util.StringUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class LoginInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {

        // 放行浏览器的 OPTIONS 预检请求
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            response.setStatus(HttpServletResponse.SC_OK);
            return false;
        }

        // 1. 从请求头中获取 Token
        // 优先读取标准 Authorization: Bearer <token>
        // 兼容旧版 token: <token>
        String token = extractToken(request);

        // 2. 验证 Token
        if (StringUtils.isEmpty(token)) {
            return noLoginResponse(response);
        }

        Claims claims = JwtUtils.parseToken(token);
        if (claims == null) {
            return noLoginResponse(response);
        }

        // 3. 验证通过，将用户名存入请求属性
        request.setAttribute("currentUser", claims.get("username"));
        return true;
    }

    /**
     * 从请求头提取 Token
     * 支持格式：
     *   Authorization: Bearer <token>
     *   token: <token> (旧版兼容)
     */
    private String extractToken(HttpServletRequest request) {
        // 标准 Bearer Token
        String authHeader = request.getHeader("Authorization");
        if (StringUtils.isNotBlank(authHeader) && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7).trim();
        }

        // 旧版兼容
        String tokenHeader = request.getHeader("token");
        if (StringUtils.isNotBlank(tokenHeader)) {
            return tokenHeader.trim();
        }

        return null;
    }

    /**
     * 返回未登录响应
     */
    private boolean noLoginResponse(HttpServletResponse response) throws Exception {
        response.setContentType("application/json;charset=utf-8");
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.getWriter().write("{\"code\":401, \"msg\":\"未登录或令牌失效\", \"data\":null}");
        return false;
    }
}