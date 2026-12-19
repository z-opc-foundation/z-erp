package com.zifang.z.erp.admin;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * z-erp 可执行管理端启动类.
 *
 * <p>必须放在 {@code com.zifang.z.erp.admin} 根包下：{@code @SpringBootApplication} 的隐式
 * 组件扫描以本类所在包为根，放进子包就扫不到兄弟包 {@code config} 里的
 * {@link com.zifang.z.erp.admin.config.ErpWebMvcConfig}，SPA 回落会静默失效
 * （表现为前端路由刷新 404）。
 *
 * <p>本包只扫自己的 config；业务 bean 由 z-erp-web 的
 * {@code META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports}
 * 以 FQCN 显式注册，不靠 @ComponentScan，避免双扫描导致 NoUniqueBeanDefinitionException。
 */
@SpringBootApplication
public class ZErpAdminApplication {

    public static void main(String[] args) {
        SpringApplication.run(ZErpAdminApplication.class, args);
    }
}
