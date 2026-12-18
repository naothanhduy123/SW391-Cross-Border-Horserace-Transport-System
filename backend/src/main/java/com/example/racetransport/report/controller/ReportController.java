package com.example.racetransport.report.controller;

import com.example.racetransport.incident.entity.IncidentSeverity;
import com.example.racetransport.incident.entity.IncidentStatus;
import com.example.racetransport.incident.repository.IncidentRepository;
import com.example.racetransport.transportationrequest.entity.RequestStatus;
import com.example.racetransport.transportationrequest.repository.TransportationRequestRepository;
import com.example.racetransport.trip.entity.TripStatus;
import com.example.racetransport.trip.repository.TransportationTripRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Arrays;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Read-only operational reports. Values are calculated from persisted operational data. */
@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasRole('LOGISTICS_MANAGER')")
@Tag(name = "Reports")
public class ReportController {
    private final TransportationTripRepository trips;
    private final TransportationRequestRepository requests;
    private final IncidentRepository incidents;

    public ReportController(TransportationTripRepository trips, TransportationRequestRepository requests,
            IncidentRepository incidents) {
        this.trips = trips;
        this.requests = requests;
        this.incidents = incidents;
    }

    @GetMapping("/transport")
    public TransportReport transport() {
        long total = trips.count();
        return new TransportReport(total,
                trips.countByStatusIn(List.of(TripStatus.IN_TRANSIT, TripStatus.AT_CHECKPOINT, TripStatus.AT_BORDER,
                        TripStatus.CUSTOMS_CLEARANCE, TripStatus.QUARANTINE, TripStatus.DELAYED)),
                trips.countByStatus(TripStatus.DELIVERED), trips.countByStatus(TripStatus.CANCELLED), 0,
                points(TripStatus.values(), s -> trips.countByStatus(s)), List.of(),
                points(RequestStatus.values(), s -> requests.countByStatus(s)), List.of(), List.of());
    }

    @GetMapping("/incidents")
    public IncidentReport incidents() {
        long total = incidents.count();
        long open = incidents.countByStatusIn(List.of(IncidentStatus.OPEN, IncidentStatus.UNDER_REVIEW,
                IncidentStatus.ACTION_REQUIRED, IncidentStatus.MONITORING));
        return new IncidentReport(total, open,
                incidents.countByStatusInAndSeverityIn(List.of(IncidentStatus.OPEN, IncidentStatus.UNDER_REVIEW,
                        IncidentStatus.ACTION_REQUIRED, IncidentStatus.MONITORING), List.of(IncidentSeverity.CRITICAL)),
                0, points(IncidentSeverity.values(), s -> incidents.countByStatusInAndSeverityIn(List.of(IncidentStatus.OPEN,
                        IncidentStatus.UNDER_REVIEW, IncidentStatus.ACTION_REQUIRED, IncidentStatus.MONITORING,
                        IncidentStatus.RESOLVED, IncidentStatus.CLOSED), List.of(s))), List.of(), List.of(), List.of(), 0);
    }

    @GetMapping("/revenue")
    public RevenueReport revenue() {
        return new RevenueReport("VND", 0, 0, 0, 0, 0, 0, List.of(), List.of(), 0,
                "Chưa có dữ liệu hóa đơn/thanh toán để tổng hợp doanh thu.");
    }

    @GetMapping("/claims")
    public ClaimReport claims() { return new ClaimReport(0, 0, 0, 0, 0, 0, List.of(), List.of()); }

    @GetMapping("/kpi")
    public KpiReport kpi() {
        long totalTrips = trips.count();
        long delivered = trips.countByStatus(TripStatus.DELIVERED);
        long activeIncidents = incidents.countByStatusIn(List.of(IncidentStatus.OPEN, IncidentStatus.UNDER_REVIEW,
                IncidentStatus.ACTION_REQUIRED, IncidentStatus.MONITORING));
        return new KpiReport(List.of(
                new Kpi("trip-delivery-rate", "Tỷ lệ chuyến đã giao", percent(delivered, totalTrips), "%", "Số chuyến DELIVERED / tổng số chuyến"),
                new Kpi("active-incidents", "Sự cố đang mở", activeIncidents, "sự cố", "OPEN, UNDER_REVIEW, ACTION_REQUIRED hoặc MONITORING"),
                new Kpi("active-requests", "Yêu cầu đang xử lý", requests.countByStatusIn(List.of(RequestStatus.SUBMITTED,
                        RequestStatus.UNDER_DOCUMENT_REVIEW, RequestStatus.COMPLIANCE_REVIEW,
                        RequestStatus.PENDING_MANAGER_APPROVAL)), "yêu cầu", "Yêu cầu chưa hoàn tất hoặc hủy")),
                "KPI được tính từ dữ liệu vận hành hiện có tại thời điểm truy vấn.");
    }

    private static double percent(long part, long total) { return total == 0 ? 0 : part * 100d / total; }

    private static <E extends Enum<E>> List<Point> points(E[] values, java.util.function.ToLongFunction<E> count) {
        return Arrays.stream(values).map(v -> new Point(v.name(), count.applyAsLong(v))).toList();
    }

    public record Point(String label, long value) { }
    public record RevenueReport(String currency, long invoicedTotal, long collectedTotal, long outstandingTotal,
            long acceptedQuoteTotal, long invoiceCount, long paidInvoiceCount, List<Point> monthly,
            List<Point> costBreakdown, long claimSettledTotal, String note) { }
    public record TransportReport(long totalTrips, long activeTrips, long deliveredTrips, long cancelledTrips,
            long horsesTransported, List<Point> tripsByStatus, List<Point> tripsByMonth,
            List<Point> requestsByStatus, List<Point> topRoutes, List<Point> byTransportMode) { }
    public record IncidentReport(long total, long open, long critical, double avgResolutionHours,
            List<Point> bySeverity, List<Point> byType, List<Point> byMonth, List<Point> byDecision,
            long totalDelayMinutes) { }
    public record ClaimReport(long total, long open, long claimedTotal, long approvedTotal, long settledTotal,
            double approvalRatioPercent, List<Point> byStatus, List<Point> byType) { }
    public record Kpi(String key, String label, double value, String unit, String description) { }
    public record KpiReport(List<Kpi> kpis, String note) { }
}
