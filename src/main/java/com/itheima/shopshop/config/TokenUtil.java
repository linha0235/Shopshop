package com.itheima.shopshop.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.WeakKeyException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

@Component
public class TokenUtil {
    private static final Logger logger = LoggerFactory.getLogger(TokenUtil.class);
    private final SecretKey secretKey;

    public TokenUtil(@Value("${app.jwt.secret:}") String secret) {
        SecretKey key = null;
        if (secret != null && !secret.trim().isEmpty()) {
            try {
                key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
            } catch (WeakKeyException wke) {
                logger.warn("Configured JWT secret is too weak ({} bits). Falling back to a generated secure key.", secret.getBytes(StandardCharsets.UTF_8).length * 8);
            }
        } else {
            logger.info("No JWT secret configured (app.jwt.secret). A generated secure key will be used. For production, set a strong secret of at least 256 bits.");
        }

        if (key == null) {
            // generate a secure 256-bit key for HS256
            key = Keys.secretKeyFor(SignatureAlgorithm.HS256);
        }
        this.secretKey = key;
    }

    public Claims parseToken(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(secretKey)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
}
