package com.workpulse.security.jwt;

import com.workpulse.auth.entity.User;
import com.workpulse.auth.enums.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;
import java.util.function.Function;

@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secretKey;

    @Value("${jwt.expiration}")
    private long expiration;

    public String generateToken(User user) {
        return Jwts.builder()
                .claim("userId", user.getId().toString())
                .claim("organizationId", user.getOrganization().getId().toString())
                .claim("role", user.getRole().name())
                .claim("tokenVersion", user.getTokenVersion())
                .subject(user.getEmail())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getSigningKey())
                .compact();
    }

    public String generateMfaChallengeToken(User user) {
        return Jwts.builder()
                .claim("purpose", "MFA_CHALLENGE")
                .claim("userId", user.getId().toString())
                .claim("organizationId", user.getOrganization().getId().toString())
                .claim("tokenVersion", user.getTokenVersion())
                .subject(user.getEmail())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 300_000L))
                .signWith(getSigningKey())
                .compact();
    }

    public String generateMfaSetupToken(User user) {
        return Jwts.builder()
                .claim("purpose", "MFA_SETUP")
                .claim("userId", user.getId().toString())
                .claim("organizationId", user.getOrganization().getId().toString())
                .claim("role", user.getRole().name())
                .claim("tokenVersion", user.getTokenVersion())
                .subject(user.getEmail())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 600_000L))
                .signWith(getSigningKey())
                .compact();
    }

    public boolean isMfaChallengeValid(String token) {
        return isPurposeTokenValid(token, "MFA_CHALLENGE");
    }

    public boolean isMfaSetupToken(String token) {
        return isPurposeTokenValid(token, "MFA_SETUP");
    }

    public String extractPurpose(String token) {
        return extractClaim(token, claims -> claims.get("purpose", String.class));
    }

    private boolean isPurposeTokenValid(String token, String purpose) {
        try {
            Claims claims = extractAllClaims(token);
            Number tokenVersion = claims.get("tokenVersion", Number.class);
            return purpose.equals(claims.get("purpose", String.class))
                    && claims.getExpiration() != null
                    && claims.getExpiration().after(new Date())
                    && tokenVersion != null;
        } catch (Exception ex) {
            return false;
        }
    }

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public UUID extractUserId(String token) {
        return UUID.fromString(extractClaim(token, claims -> claims.get("userId", String.class)));
    }

    public UUID extractOrganizationId(String token) {
        return UUID.fromString(extractClaim(token, claims -> claims.get("organizationId", String.class)));
    }

    public UserRole extractRole(String token) {
        return UserRole.valueOf(extractClaim(token, claims -> claims.get("role", String.class)));
    }

    public int extractTokenVersion(String token) {
        return extractClaim(token, claims -> {
            Number version = claims.get("tokenVersion", Number.class);
            return version == null ? 0 : version.intValue();
        });
    }

    public boolean isTokenValid(String token, String email) {
        String username = extractUsername(token);
        return username.equals(email) && !isTokenExpired(token);
    }

    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    private Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    private <T> T extractClaim(String token, Function<Claims, T> resolver) {
        Claims claims = extractAllClaims(token);
        return resolver.apply(claims);
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secretKey.getBytes(StandardCharsets.UTF_8));
    }
}
