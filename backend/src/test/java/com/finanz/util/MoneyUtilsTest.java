package com.finanz.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class MoneyUtilsTest {

    @Test
    void percentageUsesExactDecimalArithmetic() {
        // 0.1 + 0.2 con double daría 0.30000000000000004
        BigDecimal part = new BigDecimal("0.10").add(new BigDecimal("0.20"));
        assertThat(part).isEqualByComparingTo("0.30");
        assertThat(MoneyUtils.percentage(new BigDecimal("1"), new BigDecimal("3"))).isEqualByComparingTo("33.33");
    }

    @Test
    void percentageOfZeroTotalIsZero() {
        assertThat(MoneyUtils.percentage(new BigDecimal("50"), BigDecimal.ZERO)).isEqualByComparingTo("0");
    }

    @Test
    void cappedPercentageNeverExceedsHundred() {
        assertThat(MoneyUtils.cappedPercentage(new BigDecimal("750000"), new BigDecimal("500000")))
                .isEqualByComparingTo("100");
        assertThat(MoneyUtils.percentage(new BigDecimal("750000"), new BigDecimal("500000")))
                .isEqualByComparingTo("150");
    }
}
