package com.d2y.bank.features.auth.domain;

import com.d2y.bank.infrastructure.persistence.base.SoftDeletableEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Core user entity for D2YBank.
 *
 * Represents both Customer (mobile/web app) and Internal staff (CMS).
 * Role-based differentiation is handled via the `roles` relationship.
 *
 * Security considerations:
 *   - Password stored as BCrypt hash (cost 12)
 *   - NIK and phone are unique identifiers
 *   - Failed login tracking for brute-force protection
 *   - Account locking after max failed attempts (configurable via DynamicConfigService)
 */
@Entity
@Table(name = "users", indexes = {
        @Index(name = "idx_users_username", columnList = "username", unique = true),
        @Index(name = "idx_users_email", columnList = "email", unique = true),
        @Index(name = "idx_users_phone", columnList = "phone_number"),
        @Index(name = "idx_users_nik", columnList = "nik")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User extends SoftDeletableEntity {

    @Column(name = "username", nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "email", nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "phone_number", nullable = false, length = 20)
    private String phoneNumber;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 200)
    private String fullName;

    @Column(name = "nik", length = 16)
    private String nik;

    @Enumerated(EnumType.STRING)
    @Column(name = "user_type", nullable = false, length = 20)
    private UserType userType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private UserStatus status;

    @Column(name = "kyc_verified", nullable = false)
    private boolean kycVerified = false;

    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts = 0;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Column(name = "last_login_ip", length = 45)
    private String lastLoginIp;

    @Column(name = "device_id", length = 200)
    private String deviceId;

    @Column(name = "pin_hash", length = 255)
    private String pinHash;

    // ── Business Logic ─────────────────────────────────────────

    public boolean isLocked() {
        return lockedUntil != null && Instant.now().isBefore(lockedUntil);
    }

    public boolean isActive() {
        return status == UserStatus.ACTIVE && !isDeleted();
    }

    public void recordLoginSuccess(String ipAddress) {
        this.failedLoginAttempts = 0;
        this.lockedUntil = null;
        this.lastLoginAt = Instant.now();
        this.lastLoginIp = ipAddress;
    }

    public void recordLoginFailure(int maxAttempts, int lockDurationMinutes) {
        this.failedLoginAttempts++;
        if (this.failedLoginAttempts >= maxAttempts) {
            this.lockedUntil = Instant.now().plusSeconds((long) lockDurationMinutes * 60);
            this.status = UserStatus.LOCKED;
        }
    }

    public void unlock() {
        this.failedLoginAttempts = 0;
        this.lockedUntil = null;
        this.status = UserStatus.ACTIVE;
    }
}
