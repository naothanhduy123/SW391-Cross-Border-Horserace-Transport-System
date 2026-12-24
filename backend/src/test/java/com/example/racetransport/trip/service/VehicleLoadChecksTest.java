package com.example.racetransport.trip.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.racetransport.common.exception.InvalidStateException;
import com.example.racetransport.fleet.entity.Vehicle;
import com.example.racetransport.horse.entity.Horse;
import java.util.List;
import org.junit.jupiter.api.Test;

class VehicleLoadChecksTest {
    @Test void knownWeightsOverPayloadAreRejectedEvenWhenAnotherWeightIsMissing() {
        Vehicle vehicle = new Vehicle(); vehicle.setMaxPayloadKg(900);
        Horse first = new Horse(); first.setWeightKg(500);
        Horse second = new Horse(); second.setWeightKg(450);
        assertThrows(InvalidStateException.class,
                () -> VehicleLoadChecks.rejectKnownIncompatibilities(vehicle, List.of(first, second, new Horse())));
    }

    @Test void horseWiderThanCompartmentIsRejected() {
        Vehicle vehicle = new Vehicle(); vehicle.setCompartmentWidthCm(70);
        Horse horse = new Horse(); horse.setBodyWidthCm(71);
        assertThrows(InvalidStateException.class,
                () -> VehicleLoadChecks.rejectKnownIncompatibilities(vehicle, List.of(horse)));
    }

    @Test void missingMeasurementsDoNotCauseAnExceptionOrEstablishSafety() {
        assertDoesNotThrow(() -> VehicleLoadChecks.rejectKnownIncompatibilities(new Vehicle(), List.of(new Horse())));
    }
}
