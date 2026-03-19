package com.d2y.bank.security.jwt;

import com.d2y.bank.common.constants.RedisKeys;
import com.d2y.bank.infrastructure.cache.RedisService;
import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

/**
 * JWT Token Provider for D2YBank.
 *
 * Features:
 * - Access tokens (short-lived) + Refresh tokens (long-lived)
 * - Each token has a unique JTI for per-token blacklisting on logout
 * - Role/permission claims embedded in the token
 * - Redis-backed blacklist for immediate token invalidation
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtTokenProvider {

    private final JwtProperties jwtProperties;
    private final RedisService redisService;

    private SecretKey signingKey;

    @PostConstruct
    public void init() {
        byte[] keyBytes = Decoders.BASE64.decode(
                Base64.getEncoder().encodeToString(jwtProperties.getSecretKey().getBytes()));
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    // ── Token Generation ───────────────────────────────────────

    public String generateAccessToken(String userId, String username, List<String> roles) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds((long) jwtProperties.getAccessTokenExpiryMinutes() * 60);

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(userId)
                .issuer(jwtProperties.getIssuer())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .claim("username", username)
                .claim("roles", roles)
                .claim("type", "access")
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    public String generateRefreshToken(String userId) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds((long) jwtProperties.getRefreshTokenExpiryDays() * 86400);

        String jti = UUID.randomUUID().toString();
        String token = Jwts.builder()
                .id(jti)
                .subject(userId)
                .issuer(jwtProperties.getIssuer())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .claim("type", "refresh")
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();

        // Store refresh token in Redis for validation and single-use enforcement
        redisService.setString(
                RedisKeys.refreshToken(userId),
                jti,
                Duration.ofDays(jwtProperties.getRefreshTokenExpiryDays()));

        return token;
    }

    // ── Token Parsing & Validation ─────────────────────────────

    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(jwtProperties.getIssuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean validateToken(String token) {
        try {
            Claims claims = parseToken(token);
            String jti = claims.getId();

            // Check blacklist
            if (jti != null && redisService.isTokenBlacklisted(RedisKeys.tokenBlacklist(jti))) {
                log.debug("Token JTI [{}] is blacklisted", jti);
                return false;
            }

            return true;
        } catch (ExpiredJwtException e) {
            log.debug("JWT expired: {}", e.getMessage());
        } catch (MalformedJwtException e) {
            log.warn("Malformed JWT: {}", e.getMessage());
        } catch (UnsupportedJwtException e) {
            log.warn("Unsupported JWT: {}", e.getMessage());
        } catch (SecurityException e) {
            log.warn("JWT signature validation failed: {}", e.getMessage());
        } catch (Exception e) {
            log.error("JWT validation error: {}", e.getMessage());
        }
        return false;
    }

    // ── Token Extraction ───────────────────────────────────────

    public String getUserIdFromToken(String token) {
        return parseToken(token).getSubject();
    }

    public String getUsernameFromToken(String token) {
        return parseToken(token).get("username", String.class);
    }

    @SuppressWarnings("unchecked")
    public List<String> getRolesFromToken(String token) {
        Object roles = parseToken(token).get("roles");
        if (roles instanceof List<?>) {
            return (List<String>) roles;
        }
        return Collections.emptyList();
    }

    public String getJtiFromToken(String token) {
        return parseToken(token).getId();
    }

    public String getTokenType(String token) {
        return parseToken(token).get("type", String.class);
    }

    // ── Token Blacklisting (Logout) ────────────────────────────

    /**
     * Blacklists a token by its JTI.
     * The blacklist entry TTL matches the token's remaining validity
     * to avoid accumulating stale entries in Redis.
     */
    public void blacklistToken(String token) {
        try {
            Claims claims = parseToken(token);
            String jti = claims.getId();
            if (jti == null) return;

            long remainingMillis = claims.getExpiration().getTime() - System.currentTimeMillis();
            if (remainingMillis > 0) {
                redisService.blacklistToken(
                        RedisKeys.tokenBlacklist(jti),
                        Duration.ofMillis(remainingMillis));
                log.info("Token JTI [{}] blacklisted for {} ms", jti, remainingMillis);
            }
        } catch (Exception e) {
            log.error("Failed to blacklist token: {}", e.getMessage());
        }
    }

    /**
     * Validates that the provided refresh token matches the one stored in Redis
     * (single-use refresh token pattern).
     */
    public boolean validateRefreshToken(String userId, String refreshToken) {
        try {
            Claims claims = parseToken(refreshToken);
            String jti = claims.getId();
            String storedJti = redisService.getString(RedisKeys.refreshToken(userId)).orElse(null);
            return jti != null && jti.equals(storedJti);
        } catch (Exception e) {
            log.debug("Refresh token validation failed for user [{}]: {}", userId, e.getMessage());
            return false;
        }
    }

    /**
     * Invalidates the stored refresh token for a user (on logout or token rotation).
     */
    public void invalidateRefreshToken(String userId) {
        redisService.delete(RedisKeys.refreshToken(userId));
    }
}
