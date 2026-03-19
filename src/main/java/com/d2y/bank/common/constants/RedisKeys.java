package com.d2y.bank.common.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class RedisKeys {

    private static final String PREFIX = "d2ybank:";

    // ── Auth / Token ───────────────────────────────────────────
    public static final String TOKEN_BLACKLIST = PREFIX + "token:blacklist:";
    public static final String REFRESH_TOKEN = PREFIX + "token:refresh:";

    // ── Rate Limiting ──────────────────────────────────────────
    public static final String RATE_LIMIT = PREFIX + "ratelimit:";

    // ── Configuration Cache ────────────────────────────────────
    public static final String SYS_PARAM = PREFIX + "config:param:";
    public static final String SYS_PARAM_GROUP = PREFIX + "config:group:";

    // ── OTP ────────────────────────────────────────────────────
    public static final String OTP = PREFIX + "otp:";
    public static final String OTP_ATTEMPTS = PREFIX + "otp:attempts:";

    // ── Session / Device ───────────────────────────────────────
    public static final String USER_SESSION = PREFIX + "session:";
    public static final String DEVICE_BINDING = PREFIX + "device:";

    public static String tokenBlacklist(String jti) {
        return TOKEN_BLACKLIST + jti;
    }

    public static String refreshToken(String userId) {
        return REFRESH_TOKEN + userId;
    }

    public static String rateLimit(String userId) {
        return RATE_LIMIT + userId;
    }

    public static String sysParam(String key) {
        return SYS_PARAM + key;
    }

    public static String otp(String userId, String purpose) {
        return OTP + purpose + ":" + userId;
    }
}
