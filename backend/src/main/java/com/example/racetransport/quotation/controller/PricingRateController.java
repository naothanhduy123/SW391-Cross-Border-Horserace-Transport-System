package com.example.racetransport.quotation.controller;

import com.example.racetransport.quotation.dto.PricingRateRequest;
import com.example.racetransport.quotation.dto.QuoteDtos.PricingRateResponse;
import com.example.racetransport.quotation.service.PricingRateService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Thêm/sửa/bật-tắt bảng giá (chỉ Manager). Danh sách xem ở QuoteController và /api/reference/pricing-rates. */
@RestController
@Tag(name = "Pricing")
public class PricingRateController {

    private final PricingRateService service;

    public PricingRateController(PricingRateService service) {
        this.service = service;
    }

    @PostMapping("/api/pricing-rates")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('LOGISTICS_MANAGER')")
    public PricingRateResponse create(@Valid @RequestBody PricingRateRequest body) {
        return service.create(body);
    }

    @PutMapping("/api/pricing-rates/{id}")
    @PreAuthorize("hasRole('LOGISTICS_MANAGER')")
    public PricingRateResponse update(@PathVariable Long id, @Valid @RequestBody PricingRateRequest body) {
        return service.update(id, body);
    }

    @PatchMapping("/api/pricing-rates/{id}/status")
    @PreAuthorize("hasRole('LOGISTICS_MANAGER')")
    public PricingRateResponse setActive(@PathVariable Long id, @RequestBody Map<String, Boolean> body) {
        return service.setActive(id, Boolean.TRUE.equals(body.get("active")));
    }
}
