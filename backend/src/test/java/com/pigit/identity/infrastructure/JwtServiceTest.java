package com.pigit.identity.infrastructure;

import com.pigit.identity.UserPrincipal;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        SecurityProperties props = new SecurityProperties(
                900_000L, 14, 300_000L, 60_000L, false,
                Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes()),
                "Pigit"
        );
        jwtService = new JwtService("dev-only-jwt-secret-at-least-32-bytes-long!!", props);
    }

    @Test
    void accessTokenIsNotSseStreamTicket() {
        UserPrincipal principal = new UserPrincipal(1L, "090", "A", "ADMIN", "Admin", true);
        String access = jwtService.generateAccessToken(principal);
        Claims claims = jwtService.parseClaims(access);
        assertThat(jwtService.isAccessToken(claims)).isTrue();
        assertThat(jwtService.isSseStreamTicket(claims)).isFalse();
    }

    @Test
    void sseStreamTicketIsShortLivedAndTyped() {
        String ticket = jwtService.generateSseStreamTicket(42L);
        Claims claims = jwtService.parseClaims(ticket);
        assertThat(jwtService.isSseStreamTicket(claims)).isTrue();
        assertThat(jwtService.isAccessToken(claims)).isFalse();
        assertThat(claims.getSubject()).isEqualTo("42");
        assertThat(jwtService.getSseStreamTicketExpirationSeconds()).isEqualTo(60L);
    }
}
