package com.example.racetransport.horse.dto;

import com.example.racetransport.horse.entity.HorseSex;
import com.example.racetransport.horse.entity.HorseSize;
import com.example.racetransport.horse.entity.HorseStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class HorseDtos {

    private HorseDtos() { }

    public record HorseRequest(
            @NotBlank @Size(max = 150) String registeredName,
            @Size(max = 100) String breed,
            @PastOrPresent(message = "Ngày sinh không được ở tương lai") LocalDate dateOfBirth,
            HorseSex sex,
            @Size(max = 60) String color,
            @Min(100) @Max(220) Integer heightCm,
            @NotBlank @Pattern(regexp = "^[0-9A-Za-z]{9,20}$", message = "Microchip gồm 9–20 ký tự chữ/số")
            String microchipNumber,
            @NotBlank @Size(max = 50) String passportNumber,
            @Size(min = 2, max = 2) String passportCountry,
            @Size(max = 1000) String specialRequirements,
            @Size(max = 1000) String notes,
            @Min(value = 150, message = "Cân nặng từ 150 đến 1200 kg") @Max(value = 1200, message = "Cân nặng từ 150 đến 1200 kg")
            Integer weightKg,
            @Min(1) Integer bodyLengthCm,
            @Min(1) Integer bodyWidthCm,
            HorseSize sizeCategory) {

        /** Giữ tương thích với nơi gọi cũ chưa có cân nặng. */
        public HorseRequest(String registeredName, String breed, LocalDate dateOfBirth, HorseSex sex, String color,
                            Integer heightCm, String microchipNumber, String passportNumber, String passportCountry,
                            String specialRequirements, String notes) {
            this(registeredName, breed, dateOfBirth, sex, color, heightCm, microchipNumber, passportNumber,
                    passportCountry, specialRequirements, notes, null, null, null, null);
        }
        public HorseRequest(String registeredName, String breed, LocalDate dateOfBirth, HorseSex sex, String color,
                            Integer heightCm, String microchipNumber, String passportNumber, String passportCountry,
                            String specialRequirements, String notes, Integer weightKg) {
            this(registeredName, breed, dateOfBirth, sex, color, heightCm, microchipNumber, passportNumber,
                    passportCountry, specialRequirements, notes, weightKg, null, null, null);
        }
    }

    public record HorseResponse(Long id, Long ownerId, String ownerName, String registeredName, String breed,
                                LocalDate dateOfBirth, Integer ageYears, HorseSex sex, String color,
                                Integer heightCm, String microchipNumber, String passportNumber,
                                String passportCountry, String specialRequirements, String notes,
                                HorseStatus status, LocalDateTime createdAt, LocalDateTime updatedAt,
                                Integer weightKg, Integer bodyLengthCm, Integer bodyWidthCm, HorseSize sizeCategory) { }

    /** Gợi ý chuồng theo chiều cao/cân nặng: chuồng khuyến nghị + giải thích + cảnh báo. */
    public record StallRecommendationResponse(Long stallTypeId, String code, String name, Integer widthCm,
                                              BigDecimal surcharge, String currency, int bodyWidthCm,
                                              int requiredWidthCm, int weightKg, boolean weightEstimated,
                                              boolean withFoal, List<String> reasons, List<String> warnings) { }

    public record StallTypeResponse(Long id, String code, String name, Integer widthCm, String description,
                                    BigDecimal surcharge, String currency) { }
}
