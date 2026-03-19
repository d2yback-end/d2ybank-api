package com.d2y.bank.features.auth.service;

import com.d2y.bank.common.exceptions.BusinessException;
import com.d2y.bank.common.exceptions.ResourceNotFoundException;
import com.d2y.bank.common.exceptions.UnauthorizedException;
import com.d2y.bank.common.utils.MaskingUtil;
import com.d2y.bank.features.auth.domain.*;
import com.d2y.bank.features.auth.dto.AuthDto;
import com.d2y.bank.features.auth.mapper.AuthMapper;
import com.d2y.bank.features.auth.repository.RoleRepository;
import com.d2y.bank.features.auth.repository.UserRepository;
import com.d2y.bank.features.auth.repository.UserRoleRepository;
import com.d2y.bank.features.config.DynamicConfigService;
import com.d2y.bank.monitoring.audit.AuditAction;
import com.d2y.bank.monitoring.audit.AuditService;
import com.d2y.bank.security.jwt.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Auth Service — handles registration, login, logout, token refresh, password change.
 *
 * All configurable parameters (max login attempts, lock duration, etc.)
 * are read from DynamicConfigService — no hardcoded values.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final DynamicConfigService configService;
    private final AuditService auditService;

    // ═══════════════════════════════════════════════════════════
    // REGISTER
    // ═══════════════════════════════════════════════════════════

    @Transactional
    public AuthDto.RegisterResponse register(AuthDto.RegisterRequest request) {
        log.info("Processing registration for username: {}", request.getUsername());

        // Uniqueness checks
        if (userRepository.existsByUsernameAndDeletedFalse(request.getUsername())) {
            throw new BusinessException("DUPLICATE_USERNAME", "Username is already taken", HttpStatus.CONFLICT);
        }
        if (userRepository.existsByEmailAndDeletedFalse(request.getEmail())) {
            throw new BusinessException("DUPLICATE_EMAIL", "Email is already registered", HttpStatus.CONFLICT);
        }
        if (userRepository.existsByPhoneNumberAndDeletedFalse(request.getPhoneNumber())) {
            throw new BusinessException("DUPLICATE_PHONE", "Phone number is already registered", HttpStatus.CONFLICT);
        }
        if (request.getNik() != null && userRepository.existsByNikAndDeletedFalse(request.getNik())) {
            throw new BusinessException("DUPLICATE_NIK", "NIK is already registered", HttpStatus.CONFLICT);
        }

        // Build user entity
        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .phoneNumber(request.getPhoneNumber())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName())
                .nik(request.getNik())
                .userType(UserType.CUSTOMER)
                .status(UserStatus.PENDING_VERIFICATION)
                .kycVerified(false)
                .failedLoginAttempts(0)
                .build();

        User savedUser = userRepository.save(user);

        // Assign default CUSTOMER role
        Role customerRole = roleRepository.findByName("CUSTOMER")
                .orElseThrow(() -> new ResourceNotFoundException("Role", "name", "CUSTOMER"));

        UserRole userRole = UserRole.builder()
                .userId(savedUser.getId())
                .roleId(customerRole.getId())
                .assignedBy("SYSTEM")
                .build();
        userRoleRepository.save(userRole);

        // Audit
        auditService.log(AuditAction.USER_CREATE, "User", savedUser.getId().toString(),
                String.format("New user registered: %s (%s)",
                        request.getUsername(), MaskingUtil.maskEmail(request.getEmail())));

        log.info("User registered successfully: {} [id={}]", request.getUsername(), savedUser.getId());

        return AuthDto.RegisterResponse.builder()
                .userId(savedUser.getId().toString())
                .username(savedUser.getUsername())
                .message("Registration successful. Please verify your account.")
                .build();
    }

    // ═══════════════════════════════════════════════════════════
    // LOGIN
    // ═══════════════════════════════════════════════════════════

    @Transactional
    public AuthDto.LoginResponse login(AuthDto.LoginRequest request, String clientIp) {
        log.info("Login attempt for username: {}", request.getUsername());

        // Parameterized config
        int maxAttempts = configService.getInteger("auth.max.login.attempts", 5);
        int lockDurationMinutes = configService.getInteger("auth.lock.duration.minutes", 30);

        User user = userRepository.findByUsernameAndDeletedFalse(request.getUsername())
                .orElseThrow(() -> {
                    auditService.log(AuditAction.LOGIN_FAILED, "User", request.getUsername(),
                            "Login failed: user not found");
                    return new UnauthorizedException("Invalid credentials");
                });

        // Check account status
        if (!user.isActive() && user.getStatus() != UserStatus.PENDING_VERIFICATION) {
            auditService.log(AuditAction.LOGIN_FAILED, "User", user.getId().toString(),
                    "Login failed: account status is " + user.getStatus());
            throw new BusinessException("ACCOUNT_INACTIVE",
                    "Account is " + user.getStatus().name().toLowerCase().replace('_', ' '),
                    HttpStatus.FORBIDDEN);
        }

        // Check lock status
        if (user.isLocked()) {
            auditService.log(AuditAction.LOGIN_FAILED, "User", user.getId().toString(),
                    "Login failed: account is locked");
            throw new BusinessException("ACCOUNT_LOCKED",
                    "Account is locked due to too many failed attempts. Try again later.",
                    HttpStatus.FORBIDDEN);
        }

        // Verify password
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            user.recordLoginFailure(maxAttempts, lockDurationMinutes);
            userRepository.save(user);

            int remaining = maxAttempts - user.getFailedLoginAttempts();
            auditService.log(AuditAction.LOGIN_FAILED, "User", user.getId().toString(),
                    String.format("Login failed: bad password. Attempts remaining: %d", Math.max(remaining, 0)));

            log.warn("Failed login for user [{}]: attempt {}/{}", user.getUsername(),
                    user.getFailedLoginAttempts(), maxAttempts);

            if (user.isLocked()) {
                throw new BusinessException("ACCOUNT_LOCKED",
                        "Account locked after too many failed attempts. Try again in " + lockDurationMinutes + " minutes.",
                        HttpStatus.FORBIDDEN);
            }

            throw new UnauthorizedException("Invalid credentials");
        }

        // Success — reset counters and record login
        user.recordLoginSuccess(clientIp);
        if (user.getStatus() == UserStatus.PENDING_VERIFICATION) {
            // Auto-activate on first successful login (simplified; production would require OTP)
            user.setStatus(UserStatus.ACTIVE);
        }
        userRepository.save(user);

        // Generate tokens
        List<String> roles = userRoleRepository.findRoleNamesByUserId(user.getId());
        long accessTokenExpiry = (long) configService.getInteger("auth.access.token.expiry.minutes", 15) * 60;

        String accessToken = jwtTokenProvider.generateAccessToken(
                user.getId().toString(), user.getUsername(), roles);
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getId().toString());

        // Audit
        auditService.log(AuditAction.LOGIN_SUCCESS, "User", user.getId().toString(),
                String.format("Login successful from IP: %s", clientIp));

        log.info("Login successful for user [{}] from IP [{}]", user.getUsername(), clientIp);

        return AuthMapper.toLoginResponse(accessToken, refreshToken, accessTokenExpiry, user, roles);
    }

    // ═══════════════════════════════════════════════════════════
    // LOGOUT
    // ═══════════════════════════════════════════════════════════

    public void logout(String accessToken, String userId) {
        log.info("Processing logout for userId: {}", userId);

        // Blacklist the current access token
        jwtTokenProvider.blacklistToken(accessToken);

        // Invalidate the stored refresh token
        jwtTokenProvider.invalidateRefreshToken(userId);

        auditService.log(AuditAction.LOGOUT, "User", userId, "User logged out");

        log.info("Logout completed for userId: {}", userId);
    }

    // ═══════════════════════════════════════════════════════════
    // TOKEN REFRESH
    // ═══════════════════════════════════════════════════════════

    @Transactional(readOnly = true)
    public AuthDto.TokenResponse refreshToken(AuthDto.RefreshTokenRequest request) {
        String refreshToken = request.getRefreshToken();

        // Validate refresh token format and signature
        if (!jwtTokenProvider.validateToken(refreshToken)) {
            throw new UnauthorizedException("Invalid or expired refresh token");
        }

        // Verify token type
        String tokenType = jwtTokenProvider.getTokenType(refreshToken);
        if (!"refresh".equals(tokenType)) {
            throw new UnauthorizedException("Invalid token type for refresh");
        }

        String userId = jwtTokenProvider.getUserIdFromToken(refreshToken);

        // Validate against stored refresh token (single-use pattern)
        if (!jwtTokenProvider.validateRefreshToken(userId, refreshToken)) {
            log.warn("Refresh token reuse detected for userId [{}] — potential token theft", userId);
            // Invalidate all tokens for this user (security measure)
            jwtTokenProvider.invalidateRefreshToken(userId);
            throw new UnauthorizedException("Refresh token has been revoked. Please login again.");
        }

        // Verify user still exists and is active
        User user = userRepository.findByIdAndDeletedFalse(UUID.fromString(userId))
                .orElseThrow(() -> new UnauthorizedException("User not found"));

        if (!user.isActive()) {
            throw new BusinessException("ACCOUNT_INACTIVE", "Account is no longer active", HttpStatus.FORBIDDEN);
        }

        // Rotate tokens (generate new access + new refresh)
        List<String> roles = userRoleRepository.findRoleNamesByUserId(user.getId());
        long accessTokenExpiry = (long) configService.getInteger("auth.access.token.expiry.minutes", 15) * 60;

        String newAccessToken = jwtTokenProvider.generateAccessToken(
                user.getId().toString(), user.getUsername(), roles);
        String newRefreshToken = jwtTokenProvider.generateRefreshToken(user.getId().toString());

        auditService.log(AuditAction.TOKEN_REFRESH, "User", userId, "Token refreshed");

        return AuthMapper.toTokenResponse(newAccessToken, newRefreshToken, accessTokenExpiry);
    }

    // ═══════════════════════════════════════════════════════════
    // CHANGE PASSWORD
    // ═══════════════════════════════════════════════════════════

    @Transactional
    public void changePassword(String userId, AuthDto.ChangePasswordRequest request) {
        User user = userRepository.findByIdAndDeletedFalse(UUID.fromString(userId))
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            auditService.log(AuditAction.PASSWORD_CHANGE, "User", userId,
                    "Password change failed: incorrect current password");
            throw new BusinessException("WRONG_PASSWORD", "Current password is incorrect", HttpStatus.BAD_REQUEST);
        }

        // Prevent reusing the same password
        if (passwordEncoder.matches(request.getNewPassword(), user.getPasswordHash())) {
            throw new BusinessException("SAME_PASSWORD",
                    "New password must be different from current password", HttpStatus.BAD_REQUEST);
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        // Invalidate all existing tokens (force re-login)
        jwtTokenProvider.invalidateRefreshToken(userId);

        auditService.log(AuditAction.PASSWORD_CHANGE, "User", userId, "Password changed successfully");

        log.info("Password changed for user [{}]", MaskingUtil.mask(userId, 8, 4));
    }
}
