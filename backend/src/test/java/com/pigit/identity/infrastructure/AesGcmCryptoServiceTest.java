package com.pigit.identity.infrastructure;

import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AesGcmCryptoServiceTest {

    private final AesGcmCryptoService cryptoService = new AesGcmCryptoService(
            new SecurityProperties(
                    900_000L, 14, 300_000L, 60_000L, false,
                    Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes()),
                    "Pigit"
            )
    );

    @Test
    void encryptsAndDecryptsRoundTripWithUniqueIvs() {
        String secret = "JBSWY3DPEHPK3PXP";
        byte[] enc1 = cryptoService.encrypt(secret);
        byte[] enc2 = cryptoService.encrypt(secret);

        assertThat(enc1).isNotEqualTo(enc2);
        assertThat(cryptoService.decrypt(enc1)).isEqualTo(secret);
        assertThat(cryptoService.decrypt(enc2)).isEqualTo(secret);
    }

    @Test
    void rejectsTamperedCiphertext() {
        byte[] enc = cryptoService.encrypt("MY-SUPER-SECRET");
        enc[enc.length - 1] ^= 0x01;

        assertThatThrownBy(() -> cryptoService.decrypt(enc))
                .isInstanceOf(IllegalStateException.class);
    }
}
