package com.d2y.bank.features.auth.mapper;

import com.d2y.bank.features.auth.domain.User;
import com.d2y.bank.features.auth.dto.AuthDto;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AuthMapper {

    public static AuthDto.UserInfo toUserInfo(User user, List<String> roles) {
        return AuthDto.UserInfo.builder()
                .userId(user.getId().toString())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .kycVerified(user.isKycVerified())
                .roles(roles)
                .lastLoginAt(user.getLastLoginAt())
                .build();
    }

    public static AuthDto.LoginResponse toLoginResponse(String accessToken, String refreshToken,
                                                         long expiresInSeconds, User user,
                                                         List<String> roles) {
        return AuthDto.LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(expiresInSeconds)
                .user(toUserInfo(user, roles))
                .build();
    }

    public static AuthDto.TokenResponse toTokenResponse(String accessToken, String refreshToken,
                                                         long expiresInSeconds) {
        return AuthDto.TokenResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(expiresInSeconds)
                .build();
    }
}
