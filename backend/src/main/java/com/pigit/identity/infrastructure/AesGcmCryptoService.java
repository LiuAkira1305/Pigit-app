package com.pigit.identity.infrastructure;

import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

/**
 * AES-256-GCM encryption for sensitive secrets at rest (e.g., Admin TOTP secrets).
 * Wire format: [12-byte IV || ciphertext || 16-byte GCM auth tag].
 */
@Service
public class AesGcmCryptoService {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int IV_LENGTH_BYTES = 12;
    private static final int TAG_LENGTH_BITS = 128;

    private final SecretKey secretKey;
    private final SecureRandom secureRandom = new SecureRandom();

    public AesGcmCryptoService(SecurityProperties properties) {
        this.secretKey = deriveAesKey(properties.mfaEncryptionKeyBase64());
    }

    public byte[] encrypt(String plaintext) {
        if (plaintext == null) {
            throw new IllegalArgumentException("Plaintext must not be null");
        }
        try {
            byte[] iv = new byte[IV_LENGTH_BYTES];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
            byte[] cipherText = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            byte[] out = new byte[IV_LENGTH_BYTES + cipherText.length];
            System.arraycopy(iv, 0, out, 0, IV_LENGTH_BYTES);
            System.arraycopy(cipherText, 0, out, IV_LENGTH_BYTES, cipherText.length);
            return out;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Failed to encrypt secret with AES-GCM", e);
        }
    }

    public String decrypt(byte[] encrypted) {
        if (encrypted == null || encrypted.length <= IV_LENGTH_BYTES) {
            throw new IllegalArgumentException("Encrypted payload is invalid");
        }
        try {
            byte[] iv = Arrays.copyOfRange(encrypted, 0, IV_LENGTH_BYTES);
            byte[] cipherText = Arrays.copyOfRange(encrypted, IV_LENGTH_BYTES, encrypted.length);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
            byte[] plain = cipher.doFinal(cipherText);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Failed to decrypt secret with AES-GCM", e);
        }
    }

    private static SecretKey deriveAesKey(String base64Key) {
        if (base64Key == null || base64Key.isBlank()) {
            throw new IllegalStateException("MFA encryption key (pigit.security.mfa-encryption-key-base64) must be configured");
        }
        byte[] raw = Base64.getDecoder().decode(base64Key.trim());
        if (raw.length == 16 || raw.length == 24 || raw.length == 32) {
            return new SecretKeySpec(raw, "AES");
        }
        try {
            byte[] hashed = MessageDigest.getInstance("SHA-256").digest(raw);
            return new SecretKeySpec(hashed, "AES");
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
