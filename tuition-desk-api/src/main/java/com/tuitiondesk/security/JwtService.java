package com.tuitiondesk.security;

import com.tuitiondesk.entity.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Service
public class JwtService {

    private final SecretKey key;
    private final long expirationMs;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-ms:86400000}") long expirationMs) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(ensureBase64(secret)));
        this.expirationMs = expirationMs;
    }

    public String generateToken(TenantContext.AuthPrincipal principal) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("uid", principal.userId());
        claims.put("role", principal.role().name());
        if (principal.tenantId() != null) {
            claims.put("tenantId", principal.tenantId());
        }
        if (principal.tenantCode() != null) {
            claims.put("tenantCode", principal.tenantCode());
        }
        if (principal.tenantName() != null) {
            claims.put("tenantName", principal.tenantName());
        }

        Date now = new Date();
        return Jwts.builder()
                .claims(claims)
                .subject(principal.username())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expirationMs))
                .signWith(key)
                .compact();
    }

    public TenantContext.AuthPrincipal parseToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        Long tenantId = claims.get("tenantId", Long.class);
        return new TenantContext.AuthPrincipal(
                claims.get("uid", Long.class),
                claims.getSubject(),
                Role.valueOf(claims.get("role", String.class)),
                tenantId,
                claims.get("tenantCode", String.class),
                claims.get("tenantName", String.class)
        );
    }

    private static String ensureBase64(String secret) {
        // Allow plain secrets in config; pad/encode if not already base64 of 256+ bits
        try {
            byte[] decoded = Decoders.BASE64.decode(secret);
            if (decoded.length >= 32) {
                return secret;
            }
        } catch (Exception ignored) {
            // fall through
        }
        return java.util.Base64.getEncoder()
                .encodeToString(secret.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
}
