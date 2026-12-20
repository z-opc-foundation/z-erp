package com.zifang.z.erp.admin.auth;

import com.zifang.util.core.meta.Result;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 管理端登录/登出：凭据来自环境变量（fail-closed），常量时间比较，按 IP 限制失败次数。
 */
@RestController
@RequestMapping("/api/auth")
public class ErpAuthController {

    private static final int MAX_FAILS = 5;
    private static final long FAIL_WINDOW_MS = 60_000L;

    private final ErpAdminAuthProperties authProperties;
    private final TokenStore tokenStore;
    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    public ErpAuthController(ErpAdminAuthProperties authProperties, TokenStore tokenStore) {
        this.authProperties = authProperties;
        this.tokenStore = tokenStore;
    }

    @PostMapping("/login")
    public Object login(@RequestBody(required = false) Map<String, String> body,
                                             HttpServletRequest request) {
        if (!authProperties.isConfigured()) {
            return fail(503, "管理端账号未配置（需设置环境变量 ZERP_ADMIN_USERNAME / ZERP_ADMIN_PASSWORD）");
        }
        String ip = clientIp(request);
        if (isBlocked(ip)) {
            return fail(429, "登录尝试次数过多，请 1 分钟后再试");
        }
        String username = body == null ? null : body.get("username");
        String password = body == null ? null : body.get("password");
        boolean ok = constantTimeEquals(authProperties.getUsername(), username)
                & constantTimeEquals(authProperties.getPassword(), password);
        if (!ok) {
            recordFail(ip);
            return fail(401, "用户名或密码错误");
        }
        attempts.remove(ip);
        String token = tokenStore.issue();
        Map<String, Object> user = new LinkedHashMap<>();
        user.put("username", username);
        user.put("name", username);
        user.put("role", "管理员");
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", token);
        data.put("user", user);
        return Result.success(data);
    }

    @PostMapping("/logout")
    public Result<Boolean> logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        tokenStore.revoke(TokenStore.bearerOf(authorization));
        return Result.success(true);
    }

    private static boolean constantTimeEquals(String expected, String actual) {
        if (expected == null || actual == null) {
            return false;
        }
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), actual.getBytes(StandardCharsets.UTF_8));
    }

    private boolean isBlocked(String ip) {
        long now = System.currentTimeMillis();
        Attempt attempt = attempts.get(ip);
        if (attempt == null) {
            return false;
        }
        if (now - attempt.windowStart > FAIL_WINDOW_MS) {
            attempts.remove(ip, attempt);
            return false;
        }
        return attempt.count >= MAX_FAILS;
    }

    private void recordFail(String ip) {
        long now = System.currentTimeMillis();
        attempts.compute(ip, (k, old) -> {
            if (old == null || now - old.windowStart > FAIL_WINDOW_MS) {
                return new Attempt(1, now);
            }
            return new Attempt(old.count + 1, old.windowStart);
        });
    }


    /** 登录失败用裸 Map 返回干净 message（Result.fail 会带「处理失败|」前缀，登录页 toast 直接展示不好看）。 */
    private static Map<String, Object> fail(int code, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", false);
        body.put("code", code);
        body.put("message", message);
        body.put("data", null);
        return body;
    }

    private static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private static final class Attempt {
        private final int count;
        private final long windowStart;

        private Attempt(int count, long windowStart) {
            this.count = count;
            this.windowStart = windowStart;
        }
    }
}
