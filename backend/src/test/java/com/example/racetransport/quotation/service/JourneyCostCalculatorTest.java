package com.example.racetransport.quotation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class JourneyCostCalculatorTest {
    @Test
    void sumsExplicitOutboundAndReturnLegsIncludingRestAndBorderCosts() {
        var outbound = new JourneyCostCalculator.Leg("A", "B", bd("100"), bd("2"), bd("15"), bd("30"));
        var back = new JourneyCostCalculator.Leg("B", "A", bd("120"), bd("3"), bd("10"), bd("20"));
        var result = JourneyCostCalculator.calculate(List.of(outbound, back));
        assertThat(result.legs()).hasSize(2);
        assertThat(result.legs().get(0).total()).isEqualByComparingTo("245.00");
        assertThat(result.total()).isEqualByComparingTo("635.00");
    }

    @Test
    void rejectsMissingOrNegativeCosts() {
        var leg = new JourneyCostCalculator.Leg("A", "B", bd("10"), bd("2"), null, bd("0"));
        assertThatThrownBy(() -> JourneyCostCalculator.calculate(List.of(leg)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsZeroAndOverprecisionDistance() {
        var zero = new JourneyCostCalculator.Leg("A", "B", bd("0"), bd("2"), bd("0"), bd("0"));
        var precision = new JourneyCostCalculator.Leg("A", "B", bd("1.234"), bd("2"), bd("0"), bd("0"));
        assertThatThrownBy(() -> JourneyCostCalculator.calculate(List.of(zero))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> JourneyCostCalculator.calculate(List.of(precision))).isInstanceOf(IllegalArgumentException.class);
    }

    private static BigDecimal bd(String value) { return new BigDecimal(value); }
}
