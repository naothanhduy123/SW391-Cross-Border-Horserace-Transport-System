package com.example.racetransport.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.racetransport.common.util.Money;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class MoneyTest {

    @Test
    void roundsToTwoDecimalPlacesUsingHalfUp() {
        assertEquals(new BigDecimal("12.34"), Money.of("12.344"));
        assertEquals(new BigDecimal("12.35"), Money.of("12.345"));
        assertEquals(new BigDecimal("-12.35"), Money.of("-12.345"));
    }

    @Test
    void nullAmountBecomesZeroWithCurrencyScale() {
        assertEquals(new BigDecimal("0.00"), Money.of((BigDecimal) null));
        assertEquals(new BigDecimal("0.00"), Money.zero());
    }

    @Test
    void calculatesAndRoundsPercentage() {
        assertEquals(new BigDecimal("50.01"), Money.percent(new BigDecimal("100.01"), new BigDecimal("50")));
    }

    @Test
    void positiveRequiresNonNullAmountGreaterThanZero() {
        assertTrue(Money.isPositive(new BigDecimal("0.01")));
        assertFalse(Money.isPositive(BigDecimal.ZERO));
        assertFalse(Money.isPositive(new BigDecimal("-0.01")));
        assertFalse(Money.isPositive(null));
    }
}
