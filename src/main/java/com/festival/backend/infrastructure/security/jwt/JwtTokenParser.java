package com.festival.backend.infrastructure.security.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class JwtTokenParser {

    private final SecretKey key;

    public JwtTokenParser(@Value("${app.jwt.secret}") String secret) {
        byte[] bytes = secret.length() >= 64 && isBase64(secret)
                ? Decoders.BASE64.decode(secret)
                : secret.getBytes(StandardCharsets.UTF_8);
        this.key = Keys.hmacShaKeyFor(padTo32(bytes));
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

    public Optional<Claims> parse(String token) {
        try {
            return Optional.of(Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload());
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public Optional<Long> userId(String token) {
        return parse(token).map(c -> Long.parseLong(c.getSubject()));
    }

    @SuppressWarnings("unchecked")
    public Set<String> roles(String token) {
        return parse(token)
                .map(c -> (List<String>) c.get("roles", List.class))
                .stream()
                .flatMap(List::stream)
                .collect(Collectors.toSet());
    }

    public boolean isRefreshToken(String token) {
        return parse(token)
                .map(c -> "refresh".equals(c.get("type")))
                .orElse(false);
    }
}
