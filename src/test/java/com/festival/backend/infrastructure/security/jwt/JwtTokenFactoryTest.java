package com.festival.backend.infrastructure.security.jwt;

import com.festival.backend.domain.model.RoleName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenFactoryTest {

    @Test
    void accessTokenContainsSubjectAndRoles() {
        String secret = "testtesttesttesttesttesttesttesttesttesttesttesttesttesttesttest";
        JwtTokenFactory factory = new JwtTokenFactory(secret, 60, 7);
        JwtTokenParser parser = new JwtTokenParser(secret);
        String access = factory.createAccessToken(42L, "u@test.com", EnumSet.of(RoleName.PARTICIPANT));
        Optional<Long> id = parser.userId(access);
        assertThat(id).contains(42L);
        assertThat(parser.roles(access)).containsExactly("PARTICIPANT");
    }

    @Test
    void refreshTokenIsMarkedAsRefresh() {
        String secret = "testtesttesttesttesttesttesttesttesttesttesttesttesttesttesttest";
        JwtTokenFactory factory = new JwtTokenFactory(secret, 60, 7);
        JwtTokenParser parser = new JwtTokenParser(secret);
        String refresh = factory.createRefreshToken(5L);
        assertThat(parser.isRefreshToken(refresh)).isTrue();
        assertThat(parser.userId(refresh)).contains(5L);
    }
}
