package com.example.racetransport.quotation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.example.racetransport.quotation.entity.*;
import com.example.racetransport.quotation.repository.PricingRateRepository;
import com.example.racetransport.route.entity.Route;
import com.example.racetransport.route.entity.RouteStatus;
import com.example.racetransport.route.repository.RouteRepository;
import com.example.racetransport.transportationrequest.entity.TransportMode;
import com.example.racetransport.transportationrequest.entity.TransportationRequest;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class EstimateServiceTest {
    private final RouteRepository routes = mock(RouteRepository.class);
    private final DistanceEstimator distance = new DistanceEstimator(routes);
    private final PricingRateRepository rates = mock(PricingRateRepository.class);
    private final EstimateService service = new EstimateService(null, null, rates, null, distance, null);

    @Test
    void domesticRoadUsesDemoDistanceWithoutCustoms() {
        assertThat(total("VN")).isEqualByComparingTo("610");
    }

    @Test
    void internationalRoadIncludesCustomsAndTwoDaysOfEscort() {
        assertThat(total("TH")).isEqualByComparingTo("1930");
    }

    @Test
    void activeRouteTakesPriorityOverDemoAndInactiveRoutes() {
        Route activeRoadRoute = new Route();
        activeRoadRoute.setEstimatedDistanceKm(BigDecimal.valueOf(501));
        when(routes.findFirstByOriginCountryAndDestinationCountryAndTransportModeAndStatusOrderByIdAsc(
                "VN", "KH", TransportMode.ROAD, RouteStatus.ACTIVE)).thenReturn(Optional.of(activeRoadRoute));
        assertThat(total("KH")).isEqualByComparingTo("1032");
    }

    private BigDecimal total(String destination) {
        TransportationRequest request = new TransportationRequest();
        request.setOriginCountry("VN");
        request.setDestinationCountry(destination);
        request.setTransportMode(TransportMode.ROAD);
        when(rates.findApplicable(TransportMode.ROAD, destination)).thenReturn(List.of(
                rate(CostCategory.GROUND_TRANSPORT, PricingUnit.PER_KM, 2),
                rate(CostCategory.CUSTOMS, PricingUnit.PER_TRIP, 10),
                rate(CostCategory.ESCORT, PricingUnit.PER_TRIP, 10)));
        Quote quote = new Quote();
        EstimateService.applyTotals(quote, service.buildLines(request, List.of()));
        return quote.getTotalAmount();
    }

    private PricingRate rate(CostCategory category, PricingUnit unit, int price) {
        PricingRate rate = new PricingRate();
        rate.setCategory(category);
        rate.setDescription(category.name());
        rate.setUnit(unit);
        rate.setUnitPrice(BigDecimal.valueOf(price));
        return rate;
    }
}
