package com.example.racetransport.quotation.service;

import com.example.racetransport.common.exception.BadRequestException;
import com.example.racetransport.common.exception.ConflictException;
import com.example.racetransport.common.exception.NotFoundException;
import com.example.racetransport.quotation.dto.PricingRateRequest;
import com.example.racetransport.quotation.dto.QuoteDtos.PricingRateResponse;
import com.example.racetransport.quotation.entity.PricingRate;
import com.example.racetransport.quotation.repository.PricingRateRepository;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Quản lý bảng giá: Manager thêm, sửa, bật/tắt đơn giá. */
@Service
public class PricingRateService {

    private final PricingRateRepository rates;

    public PricingRateService(PricingRateRepository rates) {
        this.rates = rates;
    }

    @Transactional
    public PricingRateResponse create(PricingRateRequest r) {
        String code = r.code().trim().toUpperCase();
        if (rates.existsByCodeIgnoreCase(code)) throw new ConflictException("Mã đơn giá đã tồn tại: " + code);
        PricingRate p = new PricingRate();
        apply(p, r, code);
        return toResponse(rates.save(p));
    }

    @Transactional
    public PricingRateResponse update(Long id, PricingRateRequest r) {
        PricingRate p = rates.findById(id).orElseThrow(() -> new NotFoundException("Không tìm thấy đơn giá"));
        String code = r.code().trim().toUpperCase();
        if (rates.existsByCodeIgnoreCaseAndIdNot(code, id)) throw new ConflictException("Mã đơn giá đã tồn tại: " + code);
        apply(p, r, code);
        return toResponse(rates.save(p));
    }

    @Transactional
    public PricingRateResponse setActive(Long id, boolean active) {
        PricingRate p = rates.findById(id).orElseThrow(() -> new NotFoundException("Không tìm thấy đơn giá"));
        p.setActive(active);
        return toResponse(rates.save(p));
    }

    private void apply(PricingRate p, PricingRateRequest r, String code) {
        if (r.unitPrice().compareTo(BigDecimal.ZERO) < 0) throw new BadRequestException("Đơn giá không được âm");
        p.setCode(code);
        p.setCategory(r.category());
        p.setDescription(r.description().trim());
        p.setUnit(r.unit());
        p.setUnitPrice(r.unitPrice());
        p.setCurrency(r.currency().trim().toUpperCase());
        p.setTransportMode(r.transportMode());
        String dest = r.destinationCountry() == null ? null : r.destinationCountry().trim().toUpperCase();
        p.setDestinationCountry(dest == null || dest.isEmpty() ? null : dest);
        if (r.active() != null) p.setActive(r.active());
    }

    private PricingRateResponse toResponse(PricingRate p) {
        return new PricingRateResponse(p.getId(), p.getCode(), p.getCategory(), p.getDescription(), p.getUnit(),
                p.getUnitPrice(), p.getCurrency(), p.getTransportMode(), p.getDestinationCountry(),
                Boolean.TRUE.equals(p.getActive()));
    }
}
