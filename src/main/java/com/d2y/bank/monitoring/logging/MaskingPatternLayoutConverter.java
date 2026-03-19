package com.d2y.bank.monitoring.logging;

import ch.qos.logback.classic.pattern.MessageConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Custom Logback converter that automatically masks sensitive data
 * patterns in log messages before they are written.
 *
 * Patterns masked:
 *   - NIK (16-digit KTP number)
 *   - Account numbers (10-16 digits)
 *   - Phone numbers (Indonesian format)
 *   - Email addresses
 *   - Card numbers (PAN, 13-19 digits)
 *
 * Referenced in logback-spring.xml via:
 *   <conversionRule conversionWord="maskedMsg" converterClass="...MaskingPatternLayoutConverter"/>
 */
public class MaskingPatternLayoutConverter extends MessageConverter {

    // Order matters: most specific patterns first
    private static final Pattern[] SENSITIVE_PATTERNS = {
            // Credit/Debit card PAN (13-19 digits with optional separators)
            Pattern.compile("\\b(\\d{4})[- ]?(\\d{4})[- ]?(\\d{4})[- ]?(\\d{1,7})\\b"),

            // NIK (exactly 16 digits, standalone)
            Pattern.compile("(?<=nik[\"':=\\s]{1,5})(\\d{16})(?=\\D|$)", Pattern.CASE_INSENSITIVE),

            // Indonesian phone number
            Pattern.compile("(?<=phone[\"':=\\s]{1,5})(\\+?62|0)(\\d{2,3})(\\d{4,8})(\\d{4})"),

            // Email
            Pattern.compile("(?<=email[\"':=\\s]{1,5})([\\w.+-]{2})([\\w.+-]+)@([\\w.-]+)", Pattern.CASE_INSENSITIVE),

            // Account number (10-16 digits near "account" keyword)
            Pattern.compile("(?<=account[\"':=\\s_]{0,10})(\\d{3})(\\d{4,10})(\\d{3})", Pattern.CASE_INSENSITIVE),
    };

    private static final String[] REPLACEMENT_PATTERNS = {
            "$1-****-****-$4",        // Card PAN
            "$1************$1",        // NIK — first 4 + mask (simplified)
            "$1$2****$4",             // Phone
            "$1****@***",             // Email
            "$1****$3",               // Account
    };

    @Override
    public String convert(ILoggingEvent event) {
        String message = super.convert(event);
        return maskSensitiveData(message);
    }

    private String maskSensitiveData(String message) {
        if (message == null || message.isEmpty()) {
            return message;
        }

        String masked = message;
        for (int i = 0; i < SENSITIVE_PATTERNS.length; i++) {
            Matcher matcher = SENSITIVE_PATTERNS[i].matcher(masked);
            if (matcher.find()) {
                try {
                    masked = matcher.replaceAll(REPLACEMENT_PATTERNS[i]);
                } catch (Exception e) {
                    // Fail safe — never break logging due to masking errors
                }
            }
        }
        return masked;
    }
}
