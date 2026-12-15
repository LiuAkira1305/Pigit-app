package com.pigit.identity.infrastructure;

import com.pigit.identity.UserPrincipal;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

@Service
public class JwtService {

    public static final String TOKEN_TYPE_CLAIM = "tokenType";
    public static final String TYPE_ACCESS = "ACCESS";
    public static final String TYPE_MFA_CHALLENGE = "MFA_CHALLENGE";
    public static final String TYPE_SSE_STREAM = "SSE_STREAM";

    private final SecretKey signingKey;
    private final long accessExpirationMs;
    private final long mfaChallengeExpirationMs;
    private final long sseStreamTicketExpirationMs;

    public JwtService(
            @Value("${jwt.secret}") String secret,
            SecurityProperties securityProperties
    ) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "jwt.secret is required. Set env JWT_SECRET (openssl rand -hex 32)."
            );
        }
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalStateException(
                    "jwt.secret must be at least 32 bytes for HS256. Set a longer JWT_SECRET."
            );
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.accessExpirationMs = securityProperties.accessTokenExpirationMs();
        this.mfaChallengeExpirationMs = securityProperties.mfaChallengeExpirationMs();
        this.sseStreamTicketExpirationMs = securityProperties.sseStreamTicketExpirationMs();
    }

    public String generateAccessToken(UserPrincipal principal) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + accessExpirationMs);
        return Jwts.builder()
                .subject(String.valueOf(principal.userId()))
                .claims(Map.of(
                        TOKEN_TYPE_CLAIM, TYPE_ACCESS,
                        "phone", principal.phone(),
                        "fullName", principal.fullName(),
                        "roleCode", principal.roleCode(),
                        "roleName", principal.roleName()
                ))
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey)
                .compact();
    }

    public String generateMfaChallengeToken(Long userId) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + mfaChallengeExpirationMs);
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claims(Map.of(TOKEN_TYPE_CLAIM, TYPE_MFA_CHALLENGE))
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey)
                .compact();
    }

    /**
     * Short-lived ticket for SSE EventSource (cannot set Authorization header).
     * Delivered via HttpOnly cookie — never as a query parameter.
     */
    public String generateSseStreamTicket(Long userId) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + sseStreamTicketExpirationMs);
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claims(Map.of(TOKEN_TYPE_CLAIM, TYPE_SSE_STREAM))
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey)
                .compact();
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean isAccessToken(Claims claims) {
        Object type = claims.get(TOKEN_TYPE_CLAIM);
        return type == null || TYPE_ACCESS.equals(type);
    }

    public boolean isMfaChallengeToken(Claims claims) {
        return TYPE_MFA_CHALLENGE.equals(claims.get(TOKEN_TYPE_CLAIM));
    }

    public boolean isSseStreamTicket(Claims claims) {
        return TYPE_SSE_STREAM.equals(claims.get(TOKEN_TYPE_CLAIM));
    }

    public long getAccessExpirationSeconds() {
        return accessExpirationMs / 1000L;
    }

    public long getSseStreamTicketExpirationSeconds() {
        return sseStreamTicketExpirationMs / 1000L;
    }
}
