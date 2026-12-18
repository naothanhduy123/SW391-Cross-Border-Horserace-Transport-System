package com.example.racetransport.trip.controller;

import com.example.racetransport.common.response.PageResponse;
import com.example.racetransport.security.UserPrincipal;
import com.example.racetransport.trip.dto.TripDtos.AssignStaffRequest;
import com.example.racetransport.trip.dto.TripDtos.AssignVehicleRequest;
import com.example.racetransport.trip.dto.TripDtos.CancelTripRequest;
import com.example.racetransport.trip.dto.TripDtos.CheckpointRequest;
import com.example.racetransport.trip.dto.TripDtos.StatusUpdateRequest;
import com.example.racetransport.trip.dto.TripDtos.TrackingEventResponse;
import com.example.racetransport.trip.dto.TripDtos.TrackingResponse;
import com.example.racetransport.trip.dto.TripDtos.TimelineItem;
import com.example.racetransport.trip.dto.TripDtos.TripDetail;
import com.example.racetransport.trip.dto.TripDtos.TripSummary;
import com.example.racetransport.trip.dto.TripDtos.CreateTripRequest;
import com.example.racetransport.trip.dto.TripDtos.UpdateTripPlanRequest;
import com.example.racetransport.trip.entity.TripStatus;
import com.example.racetransport.trip.service.TripExecutionService;
import com.example.racetransport.trip.service.TripService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/trips")
@Tag(name = "Trips")
public class TripController {
    private final TripService trips;
    private final TripExecutionService execution;

    public TripController(TripService trips, TripExecutionService execution) {
        this.trips = trips;
        this.execution = execution;
    }

    @GetMapping
    public PageResponse<TripSummary> list(@AuthenticationPrincipal UserPrincipal actor,
            @RequestParam(required = false) List<TripStatus> status, @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return trips.list(actor, status, q, page, size);
    }

    @GetMapping("/{id}")
    public TripDetail get(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id) { return trips.get(actor, id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TripDetail create(@AuthenticationPrincipal UserPrincipal actor, @Valid @RequestBody CreateTripRequest body) {
        return trips.create(actor, body);
    }

    @PutMapping("/{id}")
    public TripDetail update(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id,
            @Valid @RequestBody UpdateTripPlanRequest body) { return trips.updatePlan(actor, id, body); }

    @PostMapping("/{id}/assign-vehicle")
    public TripDetail assignVehicle(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id,
            @Valid @RequestBody AssignVehicleRequest body) { return trips.assignVehicle(actor, id, body.vehicleId()); }

    @PostMapping("/{id}/assign-staff")
    public TripDetail assignStaff(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id,
            @Valid @RequestBody AssignStaffRequest body) { return trips.assignStaff(actor, id, body.staffId(), body.role()); }

    @DeleteMapping("/{id}/staff/{staffId}")
    public TripDetail unassignStaff(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id,
            @PathVariable Long staffId) { return trips.unassignStaff(actor, id, staffId); }

    @PostMapping("/{id}/cancel")
    public TripDetail cancel(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id,
            @Valid @RequestBody CancelTripRequest body) { return trips.cancel(actor, id, body.note()); }

    @PostMapping("/{id}/start")
    public TripDetail start(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id) { return execution.start(actor, id); }

    @PatchMapping("/{id}/status")
    public TripDetail updateStatus(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id,
            @Valid @RequestBody StatusUpdateRequest body) { return execution.updateStatus(actor, id, body); }

    @PostMapping("/{id}/checkpoints")
    @ResponseStatus(HttpStatus.CREATED)
    public TrackingEventResponse checkpoint(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id,
            @Valid @RequestBody CheckpointRequest body) { return execution.checkpoint(actor, id, body); }

    @GetMapping("/{id}/tracking")
    public TrackingResponse tracking(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id) { return execution.tracking(actor, id); }

    @GetMapping("/{id}/timeline")
    public List<TimelineItem> timeline(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id) { return execution.timeline(actor, id); }

    @DeleteMapping("/{id}")
    public Map<String, Boolean> archive(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id) {
        trips.archive(actor, id);
        return Map.of("archived", true);
    }

    @PostMapping("/archive-finished")
    public Map<String, Integer> archiveFinished(@AuthenticationPrincipal UserPrincipal actor,
            @RequestParam(defaultValue = "0") int olderThanDays) {
        return Map.of("archived", trips.archiveFinished(actor, olderThanDays));
    }
}
