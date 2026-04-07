package com.canteengo.security;

import com.canteengo.model.entity.User;
import com.canteengo.security.dto.AuthenticatedUser;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

@Slf4j
@Component
public class JwtUtil {

    private final SecretKey secretKey;
    private final long accessTokenExpirationMs;
    private final long refreshTokenExpirationMs;

    public JwtUtil(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration.access}") long accessTokenExpirationMs,
            @Value("${jwt.expiration.refresh}") long refreshTokenExpirationMs
    ) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTokenExpirationMs = accessTokenExpirationMs;
        this.refreshTokenExpirationMs = refreshTokenExpirationMs;
    }

    public String generateAccessToken(User user) {
        return buildToken(user, accessTokenExpirationMs, "access");
    }

    public String generateRefreshToken(User user) {
        return buildToken(user, refreshTokenExpirationMs, "refresh");
    }

    private String buildToken(User user, long expirationMs, String type) {
        Instant now = Instant.now();
        Instant expiry = now.plusMillis(expirationMs);

        Map<String, Object> claims = new HashMap<>();
        claims.put("type", type);
        claims.put("role", user.getRole().name());
        claims.put("collegeId", user.getCollege() != null ? user.getCollege().getId().toString() : null);
        claims.put("canteenId", user.getCanteen() != null ? user.getCanteen().getId().toString() : null);
        claims.put("foodcourtId", user.getFoodcourt() != null ? user.getFoodcourt().getId().toString() : null);

        return Jwts.builder()
                .subject(user.getId().toString())
                .claims(claims)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(secretKey)
                .compact();
    }

    public AuthenticatedUser parseAccessToken(String token) {
        try {
            Claims claims = parseClaims(token);
            String type = claims.get("type", String.class);
            if (!"access".equals(type)) {
                throw new JwtException("Token is not an access token");
            }
            return extractAuthenticatedUser(claims);
        } catch (ExpiredJwtException e) {
            throw e;
        } catch (JwtException e) {
            log.warn("JWT parsing failed: {}", e.getMessage());
            throw e;
        }
    }

    public AuthenticatedUser parseRefreshToken(String token) {
        try {
            Claims claims = parseClaims(token);
            String type = claims.get("type", String.class);
            if (!"refresh".equals(type)) {
                throw new JwtException("Token is not a refresh token");
            }
            return extractAuthenticatedUser(claims);
        } catch (ExpiredJwtException e) {
            throw e;
        } catch (JwtException e) {
            log.warn("Refresh token parsing failed: {}", e.getMessage());
            throw e;
        }
    }

    private AuthenticatedUser extractAuthenticatedUser(Claims claims) {
        String userIdStr = claims.getSubject();
        String roleStr = claims.get("role", String.class);
        String collegeIdStr = claims.get("collegeId", String.class);
        String canteenIdStr = claims.get("canteenId", String.class);
        String foodcourtIdStr = claims.get("foodcourtId", String.class);

        return new AuthenticatedUser(
                UUID.fromString(userIdStr),
                collegeIdStr != null ? UUID.fromString(collegeIdStr) : null,
                canteenIdStr != null ? UUID.fromString(canteenIdStr) : null,
                foodcourtIdStr != null ? UUID.fromString(foodcourtIdStr) : null,
                com.canteengo.model.enums.UserRole.valueOf(roleStr)
        );
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean validateToken(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (ExpiredJwtException e) {
            log.debug("Token expired: {}", e.getMessage());
            return false;
        } catch (JwtException | IllegalArgumentException e) {
            log.warn("Invalid JWT token: {}", e.getMessage());
            return false;
        }
    }

    public Instant getAccessTokenExpiration() {
        return Instant.now().plusMillis(accessTokenExpirationMs);
    }

    public Instant getRefreshTokenExpiration() {
        return Instant.now().plusMillis(refreshTokenExpirationMs);
    }

    public LocalDateTime getRefreshTokenExpirationLocalDateTime() {
        return LocalDateTime.ofInstant(getRefreshTokenExpiration(), ZoneId.systemDefault());
    }

    public long getAccessTokenExpirationSeconds() {
        return accessTokenExpirationMs / 1000;
    }
}
