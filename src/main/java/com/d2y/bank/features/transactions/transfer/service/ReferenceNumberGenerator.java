package com.d2y.bank.features.transactions.transfer.service;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Generates unique, human-readable transaction reference numbers.
 *
 * Format: TRF-YYYYMMDD-XXXXXXXXXXXX
 *   - TRF = prefix (transfer); can be parameterized per type
 *   - YYYYMMDD = date
 *   - XXXXXXXXXXXX = monotonic counter + random suffix for uniqueness
 *
 * Thread-safe via AtomicLong.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ReferenceNumberGenerator {

    private static final AtomicLong COUNTER = new AtomicLong(System.nanoTime() % 1_000_000);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    public static String generate(String prefix) {
        String date = LocalDate.now().format(DATE_FMT);
        long seq = COUNTER.incrementAndGet();
        long random = (long) (Math.random() * 9000) + 1000;
        return String.format("%s-%s-%08d%04d", prefix, date, seq % 100_000_000, random);
    }

    public static String transferRef() {
        return generate("TRF");
    }

    public static String paymentRef() {
        return generate("PAY");
    }

    public static String topupRef() {
        return generate("TOP");
    }
}
