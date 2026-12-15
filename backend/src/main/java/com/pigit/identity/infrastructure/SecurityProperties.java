package com.pigit.identity.infrastructure;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "pigit.security")
public record SecurityProperties(
        long accessTokenExpirationMs,
        int refreshTokenExpirationDays,
        long mfaChallengeExpirationMs,
        long sseStreamTicketExpirationMs,
        boolean cookieSecure,
        String mfaEncryptionKeyBase64,
        String totpIssuer
) {
    public SecurityProperties {
        if (accessTokenExpirationMs <= 0) {
            accessTokenExpirationMs = 900_000L; // 15 minutes
        }
        if (refreshTokenExpirationDays <= 0) {
            refreshTokenExpirationDays = 14;
        }
        if (mfaChallengeExpirationMs <= 0) {
            mfaChallengeExpirationMs = 300_000L; // 5 minutes
        }
        if (sseStreamTicketExpirationMs <= 0) {
            sseStreamTicketExpirationMs = 60_000L; // 1 minute — open EventSource promptly
        }
        if (mfaEncryptionKeyBase64 == null || mfaEncryptionKeyBase64.isBlank()) {
            throw new IllegalStateException(
                    "pigit.security.mfa-encryption-key-base64 is required. "
                            + "Set env PIGIT_MFA_ENCRYPTION_KEY (openssl rand -base64 32)."
            );
        }
        if (totpIssuer == null || totpIssuer.isBlank()) {
            totpIssuer = "Pigit";
        }
    }
}
