package com.zifang.z.erp.admin.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

/**
 * /api/** 统一鉴权拦截器：无有效 token 返回 HTTP 401 + Result 信封，
 * 与前端 request 拦截器（401 清理登录态并跳登录页）保持一致。
 */
public class TokenAuthInterceptor implements HandlerInterceptor {

    private final TokenStore tokenStore;

    public TokenAuthInterceptor(TokenStore tokenStore) {
        this.tokenStore = tokenStore;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String token = TokenStore.bearerOf(request.getHeader("Authorization"));
        if (tokenStore.isValid(token)) {
            return true;
        }
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"success\":false,\"code\":401,\"message\":\"未登录或Token无效\",\"data\":null}");
        return false;
    }
}
