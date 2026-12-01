package com.vsaas.common.security;

import com.vsaas.common.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Component
public class JwtUtils {

    public static final String TYPE_ACCESS = "access";
    public static final String TYPE_REFRESH = "refresh";

    private final JwtProperties props;

    public JwtUtils(JwtProperties props) {
        this.props = props;
    }

    private SecretKey key() {
        return Keys.hmacShaKeyFor(props.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    public String generateAccessToken(Long userId, Long tenantId, String username,
                                      Collection<String> roles, boolean platformAdmin) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("typ", TYPE_ACCESS);
        claims.put("user_id", userId);
        claims.put("tenant_id", tenantId);
        claims.put("username", username);
        claims.put("roles", new ArrayList<>(roles));
        claims.put("platform", platformAdmin);
        return build(claims, userId, props.getAccessExpireMs());
    }

    public String generateRefreshToken(Long userId, Long tenantId, int tokenVersion) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("typ", TYPE_REFRESH);
        claims.put("user_id", userId);
        claims.put("tenant_id", tenantId);
        claims.put("tv", tokenVersion);
        return build(claims, userId, props.getRefreshExpireMs());
    }

    private String build(Map<String, Object> claims, Long userId, long ttlMs) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .claims(claims)
                .id(UUID.randomUUID().toString())
                .issuer(props.getIssuer())
                .subject(String.valueOf(userId))
                .issuedAt(new Date(now))
                .expiration(new Date(now + ttlMs))
                .signWith(key(), Jwts.SIG.HS256)
                .compact();
    }

    /** 校验签名、过期、签发方；任何异常由调用方按 401 处理 */
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key())
                .requireIssuer(props.getIssuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public AuthPrincipal toPrincipal(String accessToken) {
        Claims c = parse(accessToken);
        if (!TYPE_ACCESS.equals(c.get("typ", String.class))) {
            throw new io.jsonwebtoken.JwtException("not an access token");
        }
        Long userId = ((Number) c.get("user_id")).longValue();
        Long tenantId = ((Number) c.get("tenant_id")).longValue();
        Set<String> roles = new HashSet<>();
        Object r = c.get("roles");
        if (r instanceof Collection<?> col) {
            col.forEach(o -> roles.add(String.valueOf(o)));
        }
        boolean platform = Boolean.TRUE.equals(c.get("platform"));
        return new AuthPrincipal(userId, tenantId, c.get("username", String.class),
                Collections.unmodifiableSet(roles), platform, false);
    }

    public long accessTtlSeconds() {
        return props.getAccessExpireMs() / 1000;
    }
}
