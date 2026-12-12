package com.example.racetransport.quotation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.example.racetransport.quotation.entity.*;
import com.example.racetransport.quotation.repository.PricingRateRepository;
import com.example.racetransport.transportationrequest.entity.TransportMode;
import com.example.racetransport.transportationrequest.entity.TransportationRequest;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class EstimateServiceTest {
    private final JdbcClient db = JdbcClient.create(new DriverManagerDataSource(
            "jdbc:h2:mem:estimates;MODE=MSSQLServer;DB_CLOSE_DELAY=-1"));
    private final DistanceEstimator distance = new DistanceEstimator(db);
    private final PricingRateRepository rates = mock(PricingRateRepository.class);
    private final EstimateService service = new EstimateService(null, null, rates, null, distance, null);

    EstimateServiceTest() {
        db.sql("""
                create table if not exists route (id int, origin_country varchar, destination_country varchar,
                transport_mode varchar, status varchar, estimated_distance_km decimal(10,1))
                """).update();
    }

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
        db.sql("""
                insert into route values (1,'VN','KH','ROAD','INACTIVE',100),
                (2,'VN','KH','AIR','ACTIVE',200),(3,'VN','KH','ROAD','ACTIVE',501)
                """).update();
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
