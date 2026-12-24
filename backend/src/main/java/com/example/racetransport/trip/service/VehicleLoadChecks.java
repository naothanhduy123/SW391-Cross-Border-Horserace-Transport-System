package com.example.racetransport.trip.service;

import com.example.racetransport.common.util.Guard;
import com.example.racetransport.fleet.entity.Vehicle;
import com.example.racetransport.horse.entity.Horse;
import java.util.List;

/** Rejects known physical contradictions; passing is not a safety certification. */
final class VehicleLoadChecks {
    private VehicleLoadChecks() { }

    static void rejectKnownIncompatibilities(Vehicle vehicle, List<Horse> horses) {
        long knownWeight = horses.stream().map(Horse::getWeightKg).filter(w -> w != null && w > 0)
                .mapToLong(Integer::longValue).sum();
        if (vehicle.getMaxPayloadKg() != null) {
            Guard.state(knownWeight <= vehicle.getMaxPayloadKg(),
                    "Tổng cân nặng ngựa đã biết vượt tải trọng phương tiện");
        }
        for (Horse horse : horses) {
            rejectIfExceeds(horse.getBodyLengthCm(), vehicle.getCompartmentLengthCm(), "chiều dài");
            rejectIfExceeds(horse.getBodyWidthCm(), vehicle.getCompartmentWidthCm(), "chiều rộng");
            rejectIfExceeds(horse.getHeightCm(), vehicle.getCompartmentHeightCm(), "chiều cao");
        }
    }

    private static void rejectIfExceeds(Integer horseMeasure, Integer compartmentMeasure, String dimension) {
        if (horseMeasure != null && compartmentMeasure != null) {
            Guard.state(horseMeasure <= compartmentMeasure, "Số đo " + dimension + " ngựa vượt kích thước thùng xe");
        }
    }
}
