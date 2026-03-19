package com.d2y.bank.common.utils;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Money arithmetic utility.
 * All monetary operations MUST use BigDecimal with explicit scale and rounding
 * to prevent floating-point precision errors in banking.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class MoneyUtil {

    private static final int IDR_SCALE = 0;
    private static final int FOREIGN_SCALE = 2;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_EVEN; // Banker's rounding

    private static final Locale ID_LOCALE = new Locale("id", "ID");

    public static BigDecimal add(BigDecimal a, BigDecimal b) {
        return a.add(b).setScale(IDR_SCALE, ROUNDING);
    }

    public static BigDecimal subtract(BigDecimal a, BigDecimal b) {
        return a.subtract(b).setScale(IDR_SCALE, ROUNDING);
    }

    public static BigDecimal multiply(BigDecimal amount, BigDecimal rate) {
        return amount.multiply(rate).setScale(FOREIGN_SCALE, ROUNDING);
    }

    /**
     * Scale for IDR (no decimals).
     */
    public static BigDecimal scaleIdr(BigDecimal amount) {
        return amount.setScale(IDR_SCALE, ROUNDING);
    }

    /**
     * Scale for foreign currencies (2 decimals).
     */
    public static BigDecimal scaleForeign(BigDecimal amount) {
        return amount.setScale(FOREIGN_SCALE, ROUNDING);
    }

    public static boolean isPositive(BigDecimal amount) {
        return amount != null && amount.compareTo(BigDecimal.ZERO) > 0;
    }

    public static boolean isZeroOrNegative(BigDecimal amount) {
        return amount == null || amount.compareTo(BigDecimal.ZERO) <= 0;
    }

    public static boolean isGreaterThan(BigDecimal a, BigDecimal b) {
        return a.compareTo(b) > 0;
    }

    public static boolean isGreaterThanOrEqual(BigDecimal a, BigDecimal b) {
        return a.compareTo(b) >= 0;
    }

    /**
     * Formats amount to Indonesian Rupiah display: Rp 1.500.000
     */
    public static String formatIdr(BigDecimal amount) {
        if (amount == null) return "Rp 0";
        NumberFormat nf = NumberFormat.getCurrencyInstance(ID_LOCALE);
        nf.setMaximumFractionDigits(0);
        return nf.format(amount);
    }

    /**
     * Calculates percentage: amount * (percentage / 100)
     */
    public static BigDecimal calculatePercentage(BigDecimal amount, BigDecimal percentage) {
        return amount.multiply(percentage)
                .divide(BigDecimal.valueOf(100), FOREIGN_SCALE, ROUNDING);
    }
}
