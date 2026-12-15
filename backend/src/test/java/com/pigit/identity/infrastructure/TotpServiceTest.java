package com.pigit.identity.infrastructure;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class TotpServiceTest {

    private final TotpService totpService = new TotpService(
            new SecurityProperties(
                    900_000L, 14, 300_000L, 60_000L, false,
                    Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes()),
                    "Pigit"
            )
    );

    @Test
    void generatesAndVerifiesTotpWithinAllowedClockSkew() {
        String secret = totpService.generateSecret();
        Instant now = Instant.parse("2026-12-11T09:00:15Z");

        String currentCode = totpService.generateCode(secret, now);
        assertThat(currentCode).matches("\\d{6}");
        assertThat(totpService.verifyCode(secret, currentCode, now)).isTrue();
        // ±1 step (30s) skew is allowed
        assertThat(totpService.verifyCode(secret, currentCode, now.plusSeconds(30))).isTrue();
        assertThat(totpService.verifyCode(secret, currentCode, now.minusSeconds(30))).isTrue();
        // ±3 steps (90s) must fail
        assertThat(totpService.verifyCode(secret, currentCode, now.plusSeconds(90))).isFalse();
        assertThat(totpService.verifyCode(secret, "00000a", now)).isFalse();
    }

    @Test
    void buildsValidOtpAuthUri() {
        String uri = totpService.buildOtpAuthUri("admin@pigit.vn", "JBSWY3DPEHPK3PXP");
        assertThat(uri)
                .startsWith("otpauth://totp/")
                .contains("secret=JBSWY3DPEHPK3PXP")
                .contains("issuer=Pigit")
                .contains("digits=6")
                .contains("period=30");
    }
}
