package com.example.disk.util;

import com.example.disk.common.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * JWT拦截器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    @Value("${jwt.header}")
    private String header;

    /**
     * 当前请求的用户ID（线程变量）
     */
    private static final ThreadLocal<Long> currentUserId = new ThreadLocal<>();
    private static final ThreadLocal<String> currentUsername = new ThreadLocal<>();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 放行OPTIONS请求
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String authHeader = request.getHeader(header);
        String token = jwtUtil.extractToken(authHeader);

        if (token == null || token.isEmpty()) {
            throw new BusinessException(401, "未登录或Token无效");
        }

        try {
            if (!jwtUtil.validateToken(token)) {
                throw new BusinessException(401, "Token已过期，请重新登录");
            }

            Long userId = jwtUtil.getUserId(token);
            String username = jwtUtil.getUsername(token);

            // 保存到线程变量
            currentUserId.set(userId);
            currentUsername.set(username);

            // 将用户信息存入request属性，方便后续使用
            request.setAttribute("userId", userId);
            request.setAttribute("username", username);

            return true;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Token解析失败: {}", e.getMessage());
            throw new BusinessException(401, "Token无效，请重新登录");
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        // 清理线程变量，防止内存泄漏
        currentUserId.remove();
        currentUsername.remove();
    }

    /**
     * 获取当前登录用户ID
     *
     * @return 用户ID
     */
    public static Long getCurrentUserId() {
        return currentUserId.get();
    }

    /**
     * 获取当前登录用户名
     *
     * @return 用户名
     */
    public static String getCurrentUsername() {
        return currentUsername.get();
    }
}
