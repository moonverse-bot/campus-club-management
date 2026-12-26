package org.example.campusclubmanagement.config;

import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.campusclubmanagement.entity.User;
import org.example.campusclubmanagement.mapper.UserMapper;
import org.example.campusclubmanagement.util.JwtUtil;
import org.example.campusclubmanagement.util.UserContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

/**
 * JWT 认证拦截器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final UserMapper userMapper;

    @Value("${jwt.header}")
    private String header;

    @Value("${jwt.prefix}")
    private String prefix;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 放行OPTIONS请求
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String authHeader = request.getHeader(header);
        if (authHeader == null || !authHeader.startsWith(prefix)) {
            return unauthorized(response, "未登录或Token无效");
        }

        String token = authHeader.substring(prefix.length());
        try {
            // 只解析一次，后续校验复用同一份 Claims
            Claims claims = jwtUtil.parseToken(token);
            Long userId = extractUserId(claims);
            Integer tokenVersion = jwtUtil.getVersion(claims);
            if (userId == null) {
                return unauthorized(response, "Token无效，请重新登录");
            }
            // 旧Token没有版本号声明，要求重新登录
            if (tokenVersion == null) {
                return unauthorized(response, "登录状态已失效，请重新登录");
            }

            User user = userMapper.selectById(userId);
            if (user == null) {
                return unauthorized(response, "账号不存在或已被删除");
            }
            if (!Integer.valueOf(1).equals(user.getStatus())) {
                return unauthorized(response, "账号已被禁用");
            }
            int currentVersion = user.getTokenVersion() == null ? 0 : user.getTokenVersion();
            if (tokenVersion != currentVersion) {
                return unauthorized(response, "登录状态已失效，请重新登录");
            }

            UserContext.setUserId(userId);
            UserContext.setUsername(claims.getSubject());
            return true;
        } catch (Exception e) {
            log.warn("Token解析失败: {}", e.getMessage());
            return unauthorized(response, "Token已过期或无效");
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    private Long extractUserId(Claims claims) {
        Object value = claims.get("userId");
        return value instanceof Number number ? number.longValue() : null;
    }

    private boolean unauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(401);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":401,\"message\":\"" + message + "\"}");
        return false;
    }
}
