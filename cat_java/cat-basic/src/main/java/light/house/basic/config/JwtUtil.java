package light.house.basic.config;

import cn.hutool.core.util.StrUtil;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.JWTUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
public class JwtUtil {

    @Value("${app.jwt.secret:zhongdamaopu-2024-jwt-secret-key}")
    private String secret;

    @Value("${app.jwt.expiration:2592000000}")
    private long expiration;

    public String generateToken(String openid) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("openid", openid);
        payload.put("exp", System.currentTimeMillis() + expiration);
        return JWTUtil.createToken(payload, secret.getBytes());
    }

    public String getOpenidFromToken(String token) {
        if (StrUtil.isEmpty(token)) return null;
        try {
            JWT jwt = JWTUtil.parseToken(token);
            if (jwt.setKey(secret.getBytes()).validate(0)) {
                return (String) jwt.getPayload("openid");
            }
        } catch (Exception ignored) {}
        return null;
    }
}
