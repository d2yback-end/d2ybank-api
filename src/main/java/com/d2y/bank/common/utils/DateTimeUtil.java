package com.d2y.bank.common.utils;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.*;
import java.time.format.DateTimeFormatter;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DateTimeUtil {

    public static final ZoneId JAKARTA_ZONE = ZoneId.of("Asia/Jakarta");

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter ISO_FMT = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    public static LocalDateTime nowJakarta() {
        return LocalDateTime.now(JAKARTA_ZONE);
    }

    public static LocalDate todayJakarta() {
        return LocalDate.now(JAKARTA_ZONE);
    }

    public static Instant nowInstant() {
        return Instant.now();
    }

    public static String formatDate(LocalDate date) {
        return date != null ? date.format(DATE_FMT) : null;
    }

    public static String formatDateTime(LocalDateTime dateTime) {
        return dateTime != null ? dateTime.format(DATETIME_FMT) : null;
    }

    public static String formatIso(ZonedDateTime dateTime) {
        return dateTime != null ? dateTime.format(ISO_FMT) : null;
    }

    /**
     * Returns the start of day (00:00:00) in Jakarta timezone as Instant.
     */
    public static Instant startOfDayJakarta(LocalDate date) {
        return date.atStartOfDay(JAKARTA_ZONE).toInstant();
    }

    /**
     * Returns the end of day (23:59:59.999999999) in Jakarta timezone as Instant.
     */
    public static Instant endOfDayJakarta(LocalDate date) {
        return date.atTime(LocalTime.MAX).atZone(JAKARTA_ZONE).toInstant();
    }

    public static long toEpochMillis(LocalDateTime dateTime) {
        return dateTime.atZone(JAKARTA_ZONE).toInstant().toEpochMilli();
    }
}
