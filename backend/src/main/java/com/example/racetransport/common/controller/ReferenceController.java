package com.example.racetransport.common.controller;

import com.example.racetransport.common.util.Countries;
import com.example.racetransport.horse.dto.HorseDtos.StallRecommendationResponse;
import com.example.racetransport.horse.dto.HorseDtos.StallTypeResponse;
import com.example.racetransport.horse.service.HorseService;
import com.example.racetransport.quotation.dto.QuoteDtos.PricingRateResponse;
import com.example.racetransport.quotation.service.QuoteService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Danh mục tham chiếu công khai (không chứa dữ liệu nhạy cảm). */
@RestController
@RequestMapping("/api/reference")
@Tag(name = "Reference data")
public class ReferenceController {

    private final HorseService horseService;
    private final QuoteService quoteService;

    public ReferenceController(HorseService horseService, QuoteService quoteService) {
        this.horseService = horseService;
        this.quoteService = quoteService;
    }

    /** Bảng giá tham khảo công khai (đọc từ bảng pricing_rate, không hard-code). */
    @GetMapping("/pricing-rates")
    public List<PricingRateResponse> pricingRates() {
        return quoteService.pricingRates();
    }

    /** Danh mục quốc gia DEMO. */
    @GetMapping("/countries")
    public Map<String, String> countries() {
        return Countries.all();
    }

    /** Loại chuồng vận chuyển (tiêu chuẩn / rộng / hộp riêng) và phụ phí. */
    @GetMapping("/stall-types")
    public List<StallTypeResponse> stallTypes() {
        return horseService.stallTypes();
    }

    /** Gợi ý loại chuồng theo chiều cao (cm) và cân nặng (kg, có thể bỏ trống); withFoal = ngựa cái kèm con. */
    @GetMapping("/stall-recommendation")
    public StallRecommendationResponse stallRecommendation(@RequestParam Integer heightCm,
                                                           @RequestParam(required = false) Integer weightKg,
                                                           @RequestParam(defaultValue = "false") boolean withFoal) {
        return horseService.recommendStall(heightCm, weightKg, withFoal);
    }
}
