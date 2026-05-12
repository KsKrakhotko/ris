package com.festival.backend.infrastructure.security.jwt;

import com.festival.backend.domain.model.RoleName;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class JwtTokenFactory {

    private final SecretKey key;
    private final long accessTtlSeconds;
    private final long refreshTtlSeconds;

    public JwtTokenFactory(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.access-minutes}") long accessMinutes,
            @Value("${app.jwt.refresh-days}") long refreshDays) {
        byte[] bytes = secret.length() >= 64 && isBase64(secret)
                ? Decoders.BASE64.decode(secret)
                : secret.getBytes(StandardCharsets.UTF_8);
        this.key = Keys.hmacShaKeyFor(padTo32(bytes));
        this.accessTtlSeconds = accessMinutes * 60;
        this.refreshTtlSeconds = refreshDays * 24 * 60 * 60;
    }

    private static boolean isBase64(String s) {
        try {
            Decoders.BASE64.decode(s);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static byte[] padTo32(byte[] input) {
        if (input.length >= 32) {
            return java.util.Arrays.copyOf(input, 32);
        }
        byte[] out = new byte[32];
        System.arraycopy(input, 0, out, 0, input.length);
        for (int i = input.length; i < 32; i++) {
            out[i] = (byte) i;
        }
        return out;
    }

    public String createAccessToken(long userId, String email, Set<RoleName> roles) {
        Instant now = Instant.now();
        Set<String> roleNames = roles.stream().map(Enum::name).collect(Collectors.toSet());
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("email", email)
                .claim("roles", roleNames)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(accessTtlSeconds)))
                .signWith(key)
                .compact();
    }

    public String createRefreshToken(long userId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("type", "refresh")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(refreshTtlSeconds)))
                .signWith(key)
                .compact();
    }

    public long refreshTtlSeconds() {
        return refreshTtlSeconds;
    }
}
