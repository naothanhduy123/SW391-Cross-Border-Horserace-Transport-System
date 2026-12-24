package com.example.racetransport.quotation.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Calculates explicit legs without inferring a return journey or inventing fees. */
public final class JourneyCostCalculator {
    private JourneyCostCalculator() { }

    public record Leg(String from, String to, BigDecimal distanceKm, BigDecimal pricePerKm,
                      BigDecimal restCost, BigDecimal borderCost) { }
    public record PricedLeg(Leg leg, BigDecimal distanceCost, BigDecimal total) { }
    public record Result(List<PricedLeg> legs, BigDecimal total) { }

    public static Result calculate(List<Leg> legs) {
        if (legs == null || legs.isEmpty() || legs.size() > 20) throw new IllegalArgumentException("Cần từ 1 đến 20 chặng");
        List<PricedLeg> priced = legs.stream().map(JourneyCostCalculator::price).toList();
        BigDecimal total = priced.stream().map(PricedLeg::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Result(priced, total.setScale(2, RoundingMode.HALF_UP));
    }

    private static PricedLeg price(Leg leg) {
        if (leg == null || leg.from() == null || leg.from().isBlank() || leg.to() == null || leg.to().isBlank()) {
            throw new IllegalArgumentException("Mỗi chặng cần điểm đi và điểm đến");
        }
        requireNonNegative(leg.distanceKm());
        if (leg.distanceKm().signum() == 0 || leg.distanceKm().compareTo(new BigDecimal("100000")) > 0 || leg.distanceKm().scale() > 2) {
            throw new IllegalArgumentException("Khoảng cách phải lớn hơn 0, tối đa 100000 km và 2 chữ số thập phân");
        }
        requireNonNegative(leg.pricePerKm());
        requireNonNegative(leg.restCost());
        requireNonNegative(leg.borderCost());
        BigDecimal distanceCost = leg.distanceKm().multiply(leg.pricePerKm()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = distanceCost.add(leg.restCost()).add(leg.borderCost()).setScale(2, RoundingMode.HALF_UP);
        return new PricedLeg(leg, distanceCost, total);
    }

    private static void requireNonNegative(BigDecimal value) {
        if (value == null || value.signum() < 0 || value.compareTo(new BigDecimal("100000000")) > 0 || value.scale() > 2) throw new IllegalArgumentException("Khoảng cách và chi phí phải đầy đủ, không âm và tối đa 2 chữ số thập phân");
    }
}
