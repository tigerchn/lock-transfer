package com.locktransfer.common.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class MoneyUtils {

    public static final int SCALE = 2;
    public static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(SCALE, ROUNDING);

    private MoneyUtils() {
    }

    public static BigDecimal normalize(BigDecimal amount) {
        if (amount == null) {
            return ZERO;
        }
        return amount.setScale(SCALE, ROUNDING);
    }

    public static boolean isPositive(BigDecimal amount) {
        return amount != null && normalize(amount).compareTo(ZERO) > 0;
    }

    public static BigDecimal add(BigDecimal a, BigDecimal b) {
        return normalize(a).add(normalize(b));
    }

    public static BigDecimal subtract(BigDecimal a, BigDecimal b) {
        return normalize(a).subtract(normalize(b));
    }
}
