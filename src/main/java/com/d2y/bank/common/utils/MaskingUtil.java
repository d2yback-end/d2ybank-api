package com.d2y.bank.common.utils;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.regex.Pattern;

/**
 * Masks sensitive data for logging and API responses.
 * Banking regulation requires PII masking in all logs.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class MaskingUtil {

    private static final String MASK_CHAR = "*";
    private static final Pattern EMAIL_PATTERN = Pattern.compile("([\\w.]+)@([\\w.]+)");
    private static final Pattern PHONE_PATTERN = Pattern.compile("(\\+?62|0)(\\d{2,3})(\\d+)(\\d{3})");

    /**
     * Masks account number: 1234567890 → 123****890
     */
    public static String maskAccountNumber(String accountNumber) {
        if (accountNumber == null || accountNumber.length() < 6) {
            return "****";
        }
        int showPrefix = 3;
        int showSuffix = 3;
        int maskLength = accountNumber.length() - showPrefix - showSuffix;
        return accountNumber.substring(0, showPrefix)
                + MASK_CHAR.repeat(Math.max(maskLength, 4))
                + accountNumber.substring(accountNumber.length() - showSuffix);
    }

    /**
     * Masks email: john.doe@email.com → jo*****@em*****.com
     */
    public static String maskEmail(String email) {
        if (email == null || !email.contains("@")) return "****";
        String[] parts = email.split("@");
        String localPart = parts[0];
        String domainPart = parts[1];

        String maskedLocal = localPart.length() <= 2
                ? localPart.charAt(0) + "***"
                : localPart.substring(0, 2) + MASK_CHAR.repeat(localPart.length() - 2);

        String maskedDomain;
        int dotIdx = domainPart.lastIndexOf('.');
        if (dotIdx > 2) {
            maskedDomain = domainPart.substring(0, 2)
                    + MASK_CHAR.repeat(dotIdx - 2)
                    + domainPart.substring(dotIdx);
        } else {
            maskedDomain = domainPart;
        }

        return maskedLocal + "@" + maskedDomain;
    }

    /**
     * Masks phone: 081234567890 → 0812****7890
     */
    public static String maskPhone(String phone) {
        if (phone == null || phone.length() < 8) return "****";
        int showPrefix = 4;
        int showSuffix = 4;
        int maskLength = phone.length() - showPrefix - showSuffix;
        return phone.substring(0, showPrefix)
                + MASK_CHAR.repeat(Math.max(maskLength, 4))
                + phone.substring(phone.length() - showSuffix);
    }

    /**
     * Masks NIK (KTP): 3201234567890001 → 320123******0001
     */
    public static String maskNik(String nik) {
        if (nik == null || nik.length() < 10) return "****";
        return nik.substring(0, 6) + MASK_CHAR.repeat(nik.length() - 10) + nik.substring(nik.length() - 4);
    }

    /**
     * Masks full name: John Doe Smith → Jo** D** Sm***
     */
    public static String maskName(String name) {
        if (name == null || name.isBlank()) return "****";
        String[] parts = name.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append(" ");
            String part = parts[i];
            if (part.length() <= 2) {
                sb.append(part.charAt(0)).append("*");
            } else {
                sb.append(part.substring(0, 2)).append(MASK_CHAR.repeat(part.length() - 2));
            }
        }
        return sb.toString();
    }

    /**
     * Generic: show first N and last M characters.
     */
    public static String mask(String value, int showFirst, int showLast) {
        if (value == null) return "****";
        if (value.length() <= showFirst + showLast) return MASK_CHAR.repeat(value.length());
        return value.substring(0, showFirst)
                + MASK_CHAR.repeat(value.length() - showFirst - showLast)
                + value.substring(value.length() - showLast);
    }
}
