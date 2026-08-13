package com.locktransfer.common.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MoneyUtilsTest {

    @Test
    void normalizeKeepsTwoScale() {
        assertEquals(new BigDecimal("100.10"), MoneyUtils.normalize(new BigDecimal("100.1")));
    }

    @Test
    void subtractNeverGoesToFloatingError() {
        BigDecimal result = MoneyUtils.subtract(new BigDecimal("10.00"), new BigDecimal("0.10"));
        assertEquals(new BigDecimal("9.90"), result);
    }

    @Test
    void isPositiveRejectsZero() {
        assertFalse(MoneyUtils.isPositive(BigDecimal.ZERO));
        assertTrue(MoneyUtils.isPositive(new BigDecimal("0.01")));
    }
}
