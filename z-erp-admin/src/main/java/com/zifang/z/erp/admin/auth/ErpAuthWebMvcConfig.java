package com.zifang.z.erp.admin.auth;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 管理端鉴权装配：/api/** 全部校验 token，登录/登出接口放行。
 */
@Configuration
@EnableConfigurationProperties(ErpAdminAuthProperties.class)
public class ErpAuthWebMvcConfig implements WebMvcConfigurer {

    private final TokenStore tokenStore;

    public ErpAuthWebMvcConfig(TokenStore tokenStore) {
        this.tokenStore = tokenStore;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new TokenAuthInterceptor(tokenStore))
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/auth/login", "/api/auth/logout");
    }
}
