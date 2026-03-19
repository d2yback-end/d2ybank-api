package com.d2y.bank.features.auth.controller;

import com.d2y.bank.common.constants.AppConstants;
import com.d2y.bank.common.response.ApiResponse;
import com.d2y.bank.features.auth.dto.AuthDto;
import com.d2y.bank.features.auth.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Authentication Controller.
 *
 * Public endpoints (no auth required):
 *   POST /api/v1/pub/auth/register
 *   POST /api/v1/pub/auth/login
 *   POST /api/v1/pub/auth/refresh
 *
 * Protected endpoints (auth required):
 *   POST /api/v1/client/auth/logout
 *   POST /api/v1/client/auth/change-password
 */
@RestController
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    // ── Public Endpoints ───────────────────────────────────────

    @PostMapping(AppConstants.API_V1_PUB + "/auth/register")
    public ResponseEntity<ApiResponse<AuthDto.RegisterResponse>> register(
            @Valid @RequestBody AuthDto.RegisterRequest request) {

        AuthDto.RegisterResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @PostMapping(AppConstants.API_V1_PUB + "/auth/login")
    public ResponseEntity<ApiResponse<AuthDto.LoginResponse>> login(
            @Valid @RequestBody AuthDto.LoginRequest request,
            HttpServletRequest httpRequest) {

        String clientIp = extractClientIp(httpRequest);
        AuthDto.LoginResponse response = authService.login(request, clientIp);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PostMapping(AppConstants.API_V1_PUB + "/auth/refresh")
    public ResponseEntity<ApiResponse<AuthDto.TokenResponse>> refreshToken(
            @Valid @RequestBody AuthDto.RefreshTokenRequest request) {

        AuthDto.TokenResponse response = authService.refreshToken(request);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ── Protected Endpoints (Client App) ───────────────────────

    @PostMapping(AppConstants.API_V1_CLIENT + "/auth/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @RequestHeader("Authorization") String authHeader,
            Authentication authentication) {

        String accessToken = authHeader.replace("Bearer ", "");
        String userId = authentication.getName();
        authService.logout(accessToken, userId);
        return ResponseEntity.ok(ApiResponse.ok());
    }

    @PostMapping(AppConstants.API_V1_CLIENT + "/auth/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @Valid @RequestBody AuthDto.ChangePasswordRequest request,
            Authentication authentication) {

        authService.changePassword(authentication.getName(), request);
        return ResponseEntity.ok(ApiResponse.ok());
    }

    // ── Utility ────────────────────────────────────────────────

    private String extractClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isBlank()) {
            return xRealIp;
        }
        return request.getRemoteAddr();
    }
}
