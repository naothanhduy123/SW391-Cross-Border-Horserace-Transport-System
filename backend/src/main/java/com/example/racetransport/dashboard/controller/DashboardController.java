package com.example.racetransport.dashboard.controller;

import com.example.racetransport.security.UserPrincipal;
import com.example.racetransport.transportationrequest.entity.RequestStatus;
import com.example.racetransport.transportationrequest.repository.TransportationRequestRepository;
import com.example.racetransport.trip.entity.TripStatus;
import com.example.racetransport.trip.repository.TransportationTripRepository;
import com.example.racetransport.user.entity.Role;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Role-aware landing page summary. Detailed data remains protected by its own endpoints. */
@RestController
@RequestMapping("/api/dashboard")
@Tag(name = "Dashboard")
public class DashboardController {
    private final TransportationRequestRepository requests;
    private final TransportationTripRepository trips;

    public DashboardController(TransportationRequestRepository requests, TransportationTripRepository trips) {
        this.requests = requests;
        this.trips = trips;
    }

    @GetMapping
    public DashboardResponse get(@AuthenticationPrincipal UserPrincipal actor) {
        Role role = actor.getRole();
        List<Card> cards = switch (role) {
            case CUSTOMER -> customerCards(actor.getId());
            case LOGISTICS_MANAGER -> managerCards();
            case TRANSPORT_SPECIALIST -> List.of(card("activeRequests", "Yêu cầu đang xử lý",
                    requests.countByStatusIn(reviewStatuses()), "Rà soát hồ sơ", "warning"));
            case FLEET_ROUTE_COORDINATOR -> List.of(card("readyForPlanning", "Sẵn sàng lập chuyến",
                    requests.countByStatus(RequestStatus.READY_FOR_PLANNING), null, "primary"));
            case DRIVER_ESCORT -> List.of(card("assigned", "Chuyến được phân công",
                    trips.countByStatusIn(activeTripStatuses()), "Các chuyến đang vận hành", "primary"));
        };
        return new DashboardResponse(role, "Tổng quan", cards,
                List.of(new Section("updates", "Cập nhật gần đây", List.of(), "Chưa có cập nhật mới.")), List.of(), null);
    }

    private List<Card> customerCards(Long customerId) {
        long activeRequests = requests.countByCustomerIdAndStatusIn(customerId, reviewStatuses());
        long activeTrips = trips.countByRequestCustomerIdAndStatusIn(customerId, activeTripStatuses());
        return List.of(card("activeRequests", "Yêu cầu đang xử lý", activeRequests, null, "primary"),
                card("activeTrips", "Chuyến đang vận chuyển", activeTrips, null, "success"));
    }

    private List<Card> managerCards() {
        return List.of(card("activeRequests", "Yêu cầu đang xử lý", requests.countByStatusIn(reviewStatuses()), null, "primary"),
                card("activeTrips", "Chuyến đang vận chuyển", trips.countByStatusIn(activeTripStatuses()), null, "success"),
                card("delayedTrips", "Chuyến bị trễ", trips.countByStatus(TripStatus.DELAYED), null, "warning"));
    }

    private static Card card(String key, String label, long value, String hint, String tone) {
        return new Card(key, label, Long.toString(value), hint, tone, null);
    }

    private static List<RequestStatus> reviewStatuses() {
        return List.of(RequestStatus.SUBMITTED, RequestStatus.UNDER_DOCUMENT_REVIEW, RequestStatus.INFORMATION_REQUIRED,
                RequestStatus.COMPLIANCE_REVIEW, RequestStatus.PENDING_MANAGER_APPROVAL);
    }

    private static List<TripStatus> activeTripStatuses() {
        return List.of(TripStatus.SCHEDULED, TripStatus.PREPARING, TripStatus.READY_FOR_DEPARTURE, TripStatus.IN_TRANSIT,
                TripStatus.AT_CHECKPOINT, TripStatus.AT_BORDER, TripStatus.CUSTOMS_CLEARANCE, TripStatus.QUARANTINE,
                TripStatus.DELAYED, TripStatus.ARRIVED, TripStatus.HANDOVER_PENDING);
    }

    public record DashboardResponse(Role role, String greeting, List<Card> cards, List<Section> sections,
            List<Point> chart, String chartTitle) { }
    public record Card(String key, String label, String value, String hint, String tone, String link) { }
    public record Section(String key, String title, List<Item> items, String emptyText, String link) {
        public Section(String key, String title, List<Item> items, String emptyText) { this(key, title, items, emptyText, null); }
    }
    public record Item(Long id, String title, String subtitle, String status, String meta, String link) { }
    public record Point(String label, long value) { }
}
