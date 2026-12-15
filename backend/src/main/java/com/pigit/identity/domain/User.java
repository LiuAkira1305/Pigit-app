package com.pigit.identity.domain;

import com.pigit.identity.UserPrincipal;
import jakarta.persistence.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Long userId;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(name = "phone", nullable = false, unique = true, length = 20)
    private String phone;

    @Column(name = "email", length = 120)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts = 0;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Column(name = "mfa_enabled", nullable = false)
    private boolean mfaEnabled = false;

    @Column(name = "mfa_secret_enc", columnDefinition = "VARBINARY(255)")
    private byte[] mfaSecretEnc;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected User() {
    }

    public static User create(
            Role role,
            String fullName,
            String phone,
            String email,
            String passwordHash,
            Instant now
    ) {
        User user = new User();
        user.role = role;
        user.fullName = fullName.trim();
        user.phone = phone.trim();
        user.email = normalizeEmail(email);
        user.passwordHash = passwordHash;
        user.active = true;
        user.failedLoginAttempts = 0;
        user.mfaEnabled = false;
        user.createdAt = now;
        user.updatedAt = now;
        return user;
    }

    public boolean isLockedAt(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    public int recordFailedLogin(int maxAttempts, int lockMinutes, Instant now) {
        this.failedLoginAttempts += 1;
        if (this.failedLoginAttempts >= maxAttempts) {
            this.lockedUntil = now.plus(lockMinutes, ChronoUnit.MINUTES);
        }
        this.updatedAt = now;
        return this.failedLoginAttempts;
    }

    public void recordSuccessfulLogin(Instant now) {
        this.failedLoginAttempts = 0;
        this.lockedUntil = null;
        this.lastLoginAt = now;
        this.updatedAt = now;
    }

    public void stageMfaSecret(byte[] encryptedSecret, Instant now) {
        this.mfaSecretEnc = encryptedSecret;
        this.updatedAt = now;
    }

    public void enableMfa(byte[] encryptedSecret, Instant now) {
        this.mfaSecretEnc = encryptedSecret;
        this.mfaEnabled = true;
        this.updatedAt = now;
    }

    public void confirmStagedMfa(Instant now) {
        if (this.mfaSecretEnc == null || this.mfaSecretEnc.length == 0) {
            throw new IllegalStateException("Chưa khởi tạo khóa bí mật MFA.");
        }
        this.mfaEnabled = true;
        this.updatedAt = now;
    }

    public void updateProfile(String fullName, String email, Instant now) {
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("Họ tên không được để trống.");
        }
        this.fullName = fullName.trim();
        this.email = normalizeEmail(email);
        this.updatedAt = now;
    }

    public void updateByAdmin(String fullName, String phone, String email, Role role, boolean active, Instant now) {
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("Họ tên không được để trống.");
        }
        if (phone == null || phone.trim().isEmpty()) {
            throw new IllegalArgumentException("Số điện thoại không được để trống.");
        }
        this.fullName = fullName.trim();
        this.phone = phone.trim();
        this.email = normalizeEmail(email);
        this.role = role;
        this.active = active;
        if (active) {
            this.failedLoginAttempts = 0;
            this.lockedUntil = null;
        }
        this.updatedAt = now;
    }

    public boolean toggleActive(Instant now) {
        this.active = !this.active;
        this.failedLoginAttempts = 0;
        this.lockedUntil = null;
        this.updatedAt = now;
        return this.active;
    }

    public void changePasswordHash(String encodedPasswordHash, Instant now) {
        this.passwordHash = encodedPasswordHash;
        this.failedLoginAttempts = 0;
        this.lockedUntil = null;
        this.updatedAt = now;
    }

    public UserPrincipal toPrincipal() {
        return new UserPrincipal(
                userId,
                phone,
                fullName,
                role.getRoleCode(),
                role.getRoleName(),
                active
        );
    }

    private static String normalizeEmail(String email) {
        if (email == null) {
            return null;
        }
        String trimmed = email.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public Long getUserId() {
        return userId;
    }

    public Role getRole() {
        return role;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public boolean isActive() {
        return active;
    }

    public int getFailedLoginAttempts() {
        return failedLoginAttempts;
    }

    public Instant getLockedUntil() {
        return lockedUntil;
    }

    public Instant getLastLoginAt() {
        return lastLoginAt;
    }

    public boolean isMfaEnabled() {
        return mfaEnabled;
    }

    public byte[] getMfaSecretEnc() {
        return mfaSecretEnc;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
