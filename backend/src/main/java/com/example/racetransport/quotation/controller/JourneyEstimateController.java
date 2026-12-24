package com.example.racetransport.quotation.controller;

import com.example.racetransport.common.exception.BadRequestException;
import com.example.racetransport.quotation.service.JourneyCostCalculator;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Interactive estimate only; no quote is saved or sent. */
@RestController
public class JourneyEstimateController {
    public record EstimateRequest(List<JourneyCostCalculator.Leg> legs) { }

    @PostMapping("/api/quotes/journey-estimate")
    @PreAuthorize("hasAnyRole('LOGISTICS_MANAGER','TRANSPORT_SPECIALIST','FLEET_ROUTE_COORDINATOR')")
    public JourneyCostCalculator.Result estimate(@RequestBody EstimateRequest request) {
        try {
            return JourneyCostCalculator.calculate(request.legs());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException(ex.getMessage());
        }
    }
}
