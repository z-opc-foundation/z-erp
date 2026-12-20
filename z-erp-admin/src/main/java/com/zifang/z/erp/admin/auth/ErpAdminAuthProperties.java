package com.zifang.z.erp.admin.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * z-erp 管理端登录凭据（只从环境变量注入，仓库内不落默认口令）。
 * 未配置时登录接口直接拒绝（fail-closed），避免出现默认口令后门。
 */
@ConfigurationProperties(prefix = "z.erp.console")
public class ErpAdminAuthProperties {

    private String username = "";

    private String password = "";

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public boolean isConfigured() {
        return username != null && !username.isBlank() && password != null && !password.isBlank();
    }
}
