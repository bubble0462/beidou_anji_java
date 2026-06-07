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

        // ==========================================
        // 🚨 这句话必须在最前面！放行浏览器的 OPTIONS 预检请求 🚨
        // ==========================================
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            // 给 OPTIONS 请求加上允许跨域的响应头
            response.setHeader("Access-Control-Allow-Origin", "*");
            response.setHeader("Access-Control-Allow-Methods", "POST, GET, OPTIONS, DELETE, PUT");
            response.setHeader("Access-Control-Allow-Headers", "token, Content-Type");
            response.setStatus(HttpServletResponse.SC_OK);
            return false; // 直接拦截返回，不往下执行 Token 校验
        }

        // 1. 放行 OPTIONS 请求 (浏览器跨域预检，这个必须放行)
        if ("OPTIONS".equals(request.getMethod())) {
            return true;
        }

        // 2. 从请求头里拿 Token
        // 前端约定: Header 里的 key 叫 "token"
        String token = request.getHeader("token");

        // 3. 如果没带 Token，或者 Token 是假的
        if (StringUtils.isEmpty(token)) {
            return noLoginResponse(response);
        }

        Claims claims = JwtUtils.parseToken(token);
        if (claims == null) {
            return noLoginResponse(response);
        }

        // 4. 验证通过，放行！
        // 可以把用户名存进去，后面 Controller 如果要用
        request.setAttribute("currentUser", claims.get("username"));
        return true;
    }

    // 告诉前端：你没登录 (返回 401)
    private boolean noLoginResponse(HttpServletResponse response) throws Exception {
        response.setContentType("application/json;charset=utf-8");
        // 返回一段 JSON 给前端，前端看到 code=401 就会自动跳到登录页
        response.getWriter().write("{\"code\":401, \"msg\":\"未登录或令牌失效\", \"data\":null}");
        return false;
    }
}
