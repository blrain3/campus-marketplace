package com.campus.marketplace.config;

import com.campus.marketplace.common.BizException;
import com.campus.marketplace.common.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    public AuthInterceptor(JwtUtil jwtUtil) { this.jwtUtil = jwtUtil; }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
        String auth = request.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) throw new BizException(401, "未登录");
        String token = auth.substring(7);
        Long userId = jwtUtil.verify(token);
        String role = jwtUtil.role(token);
        AuthContext.set(userId, role);
        if (request.getRequestURI().startsWith("/api/admin") && !"admin".equals(role)) {
            throw BizException.forbidden("无权限访问管理接口");
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        AuthContext.clear();
    }
}
