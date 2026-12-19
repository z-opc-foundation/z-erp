package com.zifang.z.erp.admin.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 前端 history 路由的 SPA 回落。
 *
 * <p>只覆盖 /z-erp/** 前缀（前端路由表 pages-manifest.tsx 的全部路径都在此下）。
 * 刻意不做 "/** 转发 index.html"：那会把未匹配的 /api/** 变成 200 text/html，
 * 让接口探测的「全 200」判据失效（前端探针会误判后端可用）。
 *
 * <p>PathPatternParser 不允许 {@code /**} 后再跟模式段，故按有限深度枚举非资源路径段；
 * 含 {@code .} 的路径（静态资源）不转发。
 */
@Configuration
public class ErpWebMvcConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/z-erp").setViewName("forward:/index.html");
        registry.addViewController("/z-erp/{p1:[^\\.]+}").setViewName("forward:/index.html");
        registry.addViewController("/z-erp/{p1:[^\\.]+}/{p2:[^\\.]+}").setViewName("forward:/index.html");
        registry.addViewController("/z-erp/{p1:[^\\.]+}/{p2:[^\\.]+}/{p3:[^\\.]+}")
                .setViewName("forward:/index.html");
    }
}
