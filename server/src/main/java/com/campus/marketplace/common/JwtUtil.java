package com.campus.marketplace.common;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** 轻量 HS256 JWT 实现，只放 userId 与 role，不放敏感信息。 */
public class JwtUtil {

    private final String secret;
    private final long ttlSeconds;

    public JwtUtil(String secret, long ttlSeconds) {
        this.secret = secret;
        this.ttlSeconds = ttlSeconds;
    }

    public String create(Long userId, String role) {
        long exp = System.currentTimeMillis() / 1000 + ttlSeconds;
        String header = b64("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
        String payload = b64("{\"sub\":\"" + userId + "\",\"role\":\"" + role + "\",\"exp\":" + exp + "}");
        String sign = sign(header + "." + payload);
        return header + "." + payload + "." + sign;
    }

    /** 校验失败抛 BizException(401)。返回 userId。 */
    public Long verify(String token) {
        if (token == null || token.isBlank()) throw new BizException(401, "未登录");
        String[] parts = token.split("\\.");
        if (parts.length != 3) throw new BizException(401, "token 格式错误");
        String expect = sign(parts[0] + "." + parts[1]);
        if (!expect.equals(parts[2])) throw new BizException(401, "token 签名无效");
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        long exp = Long.parseLong(payload.replaceAll(".*\"exp\":(\\d+).*", "$1"));
        if (exp * 1000 < System.currentTimeMillis()) throw new BizException(401, "token 已过期");
        return Long.parseLong(payload.replaceAll(".*\"sub\":\"(\\d+)\".*", "$1"));
    }

    public String role(String token) {
        String payload = new String(Base64.getUrlDecoder().decode(token.split("\\.")[1]), StandardCharsets.UTF_8);
        return payload.replaceAll(".*\"role\":\"([a-z]+)\".*", "$1");
    }

    private String sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private String b64(String s) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }
}
