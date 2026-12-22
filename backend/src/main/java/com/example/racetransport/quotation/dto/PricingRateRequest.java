package com.example.racetransport.quotation.dto;

import com.example.racetransport.quotation.entity.CostCategory;
import com.example.racetransport.quotation.entity.PricingUnit;
import com.example.racetransport.transportationrequest.entity.TransportMode;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Dữ liệu thêm/sửa một dòng bảng giá (do Manager nhập, không hard-code). */
public record PricingRateRequest(
        @NotBlank @Size(max = 40) String code,
        @NotNull CostCategory category,
        @NotBlank @Size(max = 200) String description,
        @NotNull PricingUnit unit,
        @NotNull @DecimalMin(value = "0.0", inclusive = true) BigDecimal unitPrice,
        @NotBlank @Size(min = 3, max = 3) String currency,
        TransportMode transportMode,
        @Size(max = 2) String destinationCountry,
        Boolean active) { }
