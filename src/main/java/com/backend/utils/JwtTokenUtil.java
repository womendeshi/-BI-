package com.backend.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Component
public class JwtTokenUtil {

    private static String SECRET;
    private static Long EXPIRATION;

    @Value("${jwt.secret:mySecretKey12345678901234567890123456789012}")
    public void setSecret(String secret) {
        JwtTokenUtil.SECRET = secret;
    }

    @Value("${jwt.expiration:86400000}")
    public void setExpiration(Long expiration) {
        JwtTokenUtil.EXPIRATION = expiration;
    }

    // 生成密钥
    private static SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(SECRET.getBytes());
    }

    /**
     * 生成令牌 - 静态方法
     */
    public static String generateToken(String username) {
        return generateToken(username, new HashMap<>());
    }

    /**
     * 生成令牌（带额外 claims）- 静态方法
     */
    public static String generateToken(String username, Map<String, Object> claims) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + getExpiration());

        return Jwts.builder()
                .claims(claims)
                .subject(username)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * 从令牌中获取用户名 - 静态方法
     */
    public static String getUsernameFromToken(String token) {
        return parseToken(token).getSubject();
    }

    /**
     * 解析令牌 - 静态方法
     */
    public static Claims parseToken(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (JwtException e) {
            throw new RuntimeException("JWT验证失败: " + e.getMessage());
        }
    }

    /**
     * 验证令牌是否有效 - 静态方法
     */
    public static boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 检查令牌是否过期 - 静态方法
     */
    public static boolean isTokenExpired(String token) {
        try {
            Date expiration = parseToken(token).getExpiration();
            return expiration.before(new Date());
        } catch (ExpiredJwtException e) {
            return true;
        } catch (Exception e) {
            return true;
        }
    }

    /**
     * 获取令牌剩余有效时间（毫秒）- 静态方法
     */
    public static long getRemainingTime(String token) {
        try {
            Date expiration = parseToken(token).getExpiration();
            return expiration.getTime() - System.currentTimeMillis();
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * 获取过期时间，处理null值
     */
    private static long getExpiration() {
        return EXPIRATION != null ? EXPIRATION : 86400000L; // 默认24小时
    }

    /**
     * 生成令牌 - 只传递claims，自动提取用户名
     */
    public static String generateTokenFromClaims(Map<String, Object> claims) {
        String username = extractUsernameFromClaims(claims);
        return generateToken(username, claims);
    }

    /**
     * 从claims中提取用户名
     */
    private static String extractUsernameFromClaims(Map<String, Object> claims) {
        if (claims.containsKey("username")) {
            return (String) claims.get("username");
        }
        if (claims.containsKey("name")) {
            return (String) claims.get("name");
        }
        if (claims.containsKey("sub")) {
            return (String) claims.get("sub");
        }
        throw new IllegalArgumentException("无法从claims中提取用户名，请确保包含username、name或sub字段");
    }

    /**
     * 刷新令牌 - 静态方法
     */
    public static String refreshToken(String token) {
        Claims claims = parseToken(token);
        return generateToken(claims.getSubject(), claims);
    }

    /**
     * 获取令牌签发时间 - 静态方法
     */
    public static Date getIssuedAt(String token) {
        return parseToken(token).getIssuedAt();
    }

    /**
     * 获取令牌过期时间 - 静态方法
     */
    public static Date getExpiration(String token) {
        return parseToken(token).getExpiration();
    }

    /**
     * 从令牌中获取用户ID - 静态方法
     * @param token JWT令牌
     * @return 用户ID（Long类型）
     */
    public static Long getUserIdFromToken(String token) {
        Claims claims = parseToken(token);
        // 从claims中获取"id"字段，转换为Long类型（与存入时的类型一致）
        return claims.get("id", Long.class);
    }
}