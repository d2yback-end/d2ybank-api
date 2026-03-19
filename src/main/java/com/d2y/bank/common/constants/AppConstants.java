package com.d2y.bank.common.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AppConstants {

    // ── API Versioning ─────────────────────────────────────────
    public static final String API_V1 = "/api/v1";
    public static final String API_V1_PUB = API_V1 + "/pub";
    public static final String API_V1_CMS = API_V1 + "/cms";
    public static final String API_V1_CLIENT = API_V1 + "/client";

    // ── Default Pagination ─────────────────────────────────────
    public static final String DEFAULT_PAGE = "0";
    public static final String DEFAULT_PAGE_SIZE = "20";
    public static final int MAX_PAGE_SIZE = 100;

    // ── Currency ───────────────────────────────────────────────
    public static final String DEFAULT_CURRENCY = "IDR";

    // ── Date Formats ───────────────────────────────────────────
    public static final String DATE_FORMAT = "yyyy-MM-dd";
    public static final String DATETIME_FORMAT = "yyyy-MM-dd'T'HH:mm:ss";
    public static final String TIMEZONE = "Asia/Jakarta";

    // ── System User ────────────────────────────────────────────
    public static final String SYSTEM_USER = "SYSTEM";

    // ── Headers ────────────────────────────────────────────────
    public static final String HEADER_TRACE_ID = "X-Trace-Id";
    public static final String HEADER_DEVICE_ID = "X-Device-Id";
    public static final String HEADER_CHANNEL = "X-Channel";
}
