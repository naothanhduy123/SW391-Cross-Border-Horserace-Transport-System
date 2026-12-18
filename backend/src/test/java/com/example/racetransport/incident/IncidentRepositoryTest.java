package com.example.racetransport.incident;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.racetransport.incident.entity.Incident;
import com.example.racetransport.incident.entity.IncidentAction;
import com.example.racetransport.incident.entity.IncidentActionType;
import com.example.racetransport.incident.entity.IncidentSeverity;
import com.example.racetransport.incident.entity.IncidentStatus;
import com.example.racetransport.incident.entity.IncidentType;
import com.example.racetransport.incident.entity.OperationalDecision;
import com.example.racetransport.incident.repository.IncidentActionRepository;
import com.example.racetransport.incident.repository.IncidentRepository;
import com.example.racetransport.route.entity.Route;
import com.example.racetransport.route.entity.RouteStatus;
import com.example.racetransport.transportationrequest.entity.MovementType;
import com.example.racetransport.transportationrequest.entity.RequestStatus;
import com.example.racetransport.transportationrequest.entity.TransportMode;
import com.example.racetransport.transportationrequest.entity.TransportPurpose;
import com.example.racetransport.transportationrequest.entity.TransportationRequest;
import com.example.racetransport.trip.entity.TransportationTrip;
import com.example.racetransport.trip.entity.TripStaffAssignment;
import com.example.racetransport.trip.entity.TripStatus;
import com.example.racetransport.user.entity.AppUser;
import com.example.racetransport.user.entity.Role;
import com.example.racetransport.user.entity.StaffRole;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest(showSql = false)
@ActiveProfiles("test")
class IncidentRepositoryTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 18, 8, 0);

    @Autowired
    private EntityManager em;
    @Autowired
    private IncidentRepository incidents;
    @Autowired
    private IncidentActionRepository actions;

    private AppUser customer;
    private AppUser coordinator;
    private TransportationTrip trip;

    @BeforeEach
    void setUp() {
        customer = user("owner", Role.CUSTOMER);
        coordinator = user("coordinator", Role.FLEET_ROUTE_COORDINATOR);
        trip = trip("01", customer);
    }

    @Test
    void searchScopesOpenIncidentsToCustomerOrAssignedStaff() {
        AppUser driver = user("driver", Role.DRIVER_ESCORT);
        TripStaffAssignment assignment = new TripStaffAssignment();
        assignment.setTrip(trip);
        assignment.setStaff(driver);
        assignment.setAssignmentRole(StaffRole.DRIVER);
        assignment.setAssignedBy(coordinator);
        assignment.setAssignedAt(START);
        em.persist(assignment);

        incident(trip, "A", IncidentSeverity.HIGH);
        incident(trip, "B", IncidentSeverity.LOW);
        incident(trip, "C", IncidentSeverity.HIGH).setStatus(IncidentStatus.CLOSED);
        TransportationTrip other = trip("02", user("other", Role.CUSTOMER));
        incident(other, "D", IncidentSeverity.HIGH);
        em.flush();
        em.clear();

        assertThat(search(null, customer.getId(), null)).containsExactly("A");
        assertThat(search(null, null, driver.getId())).containsExactly("A");
        assertThat(search(other.getId(), null, driver.getId())).isEmpty();
        assertThat(search(other.getId(), null, null)).containsExactly("D");
    }

    @Test
    void checksOtherUnresolvedRisksOnTheSameTripBeforeResuming() {
        Incident current = incident(trip, "A", IncidentSeverity.CRITICAL);
        incident(trip("02", customer), "B", IncidentSeverity.HIGH);
        Incident other = incident(trip, "C", IncidentSeverity.MEDIUM);
        assertThat(incidents.existsOtherBlocking(trip.getId(), current.getId())).isFalse();

        other.setDecision(OperationalDecision.STOP);
        assertThat(incidents.existsOtherBlocking(trip.getId(), current.getId())).isTrue();
        other.setDecision(null);
        other.setSeverity(IncidentSeverity.HIGH);
        assertThat(incidents.existsOtherBlocking(trip.getId(), current.getId())).isTrue();
        other.setSeverity(IncidentSeverity.CRITICAL);
        assertThat(incidents.existsOtherBlocking(trip.getId(), current.getId())).isTrue();
        other.setDecision(OperationalDecision.MONITOR);
        assertThat(incidents.existsOtherBlocking(trip.getId(), current.getId())).isFalse();
        other.setDecision(OperationalDecision.STOP);
        other.setStatus(IncidentStatus.RESOLVED);
        assertThat(incidents.existsOtherBlocking(trip.getId(), current.getId())).isFalse();
    }

    @Test
    void actionHistoryUsesEventTimeThenIdAndExcludesOtherIncidents() {
        Incident incident = incident(trip, "A", IncidentSeverity.HIGH);
        action(incident, "Later", START.plusMinutes(5));
        action(incident, "First", START);
        action(incident, "Second", START);
        action(incident(trip, "B", IncidentSeverity.LOW), "Other", START);
        em.flush();
        em.clear();

        assertThat(actions.findByIncidentIdOrderByPerformedAtAscIdAsc(incident.getId()))
                .extracting(IncidentAction::getNote).containsExactly("First", "Second", "Later");
    }

    private List<String> search(Long tripId, Long customerId, Long staffId) {
        return incidents.search(List.of(IncidentStatus.OPEN), List.of(IncidentSeverity.HIGH),
                        tripId, customerId, staffId, PageRequest.of(0, 10))
                .map(Incident::getIncidentNumber).getContent();
    }

    private AppUser user(String name, Role role) {
        AppUser user = new AppUser();
        user.setEmail(name + "@example.test");
        user.setFullName(name);
        user.setPasswordHash("unused");
        user.setRole(role);
        em.persist(user);
        return user;
    }

    private TransportationTrip trip(String code, AppUser owner) {
        Route route = new Route();
        route.setRouteCode("RT-" + code);
        route.setName("Vietnam to Cambodia");
        route.setOriginCountry("VN");
        route.setOriginLocation("Ho Chi Minh City");
        route.setDestinationCountry("KH");
        route.setDestinationLocation("Phnom Penh");
        route.setTransportMode(TransportMode.ROAD);
        route.setStatus(RouteStatus.ACTIVE);
        em.persist(route);

        TransportationRequest request = new TransportationRequest();
        request.setRequestNumber("REQ-" + code);
        request.setCustomer(owner);
        request.setOriginCountry(route.getOriginCountry());
        request.setOriginAddress(route.getOriginLocation());
        request.setDestinationCountry(route.getDestinationCountry());
        request.setDestinationAddress(route.getDestinationLocation());
        request.setRequestedDepartureDate(START.toLocalDate());
        request.setMovementType(MovementType.PERMANENT);
        request.setPurpose(TransportPurpose.RACING);
        request.setTransportMode(route.getTransportMode());
        request.setStatus(RequestStatus.TRIP_PLANNED);
        em.persist(request);

        TransportationTrip result = new TransportationTrip();
        result.setTripNumber("TRIP-" + code);
        result.setRequest(request);
        result.setRoute(route);
        result.setCoordinator(coordinator);
        result.setPlannedDeparture(START);
        result.setPlannedArrival(START.plusHours(10));
        result.setStatus(TripStatus.IN_TRANSIT);
        em.persist(result);
        return result;
    }

    private Incident incident(TransportationTrip transport, String number, IncidentSeverity severity) {
        Incident incident = new Incident();
        incident.setIncidentNumber(number);
        incident.setTrip(transport);
        incident.setReportedBy(coordinator);
        incident.setIncidentType(IncidentType.BORDER_DELAY);
        incident.setSeverity(severity);
        incident.setTitle("Delay");
        incident.setDescription("Waiting at the border");
        incident.setStatus(IncidentStatus.OPEN);
        incident.setReportedAt(START);
        return incidents.save(incident);
    }

    private void action(Incident incident, String note, LocalDateTime at) {
        IncidentAction action = new IncidentAction();
        action.setIncident(incident);
        action.setActionType(IncidentActionType.NOTE);
        action.setNote(note);
        action.setPerformedBy(coordinator);
        action.setPerformedAt(at);
        actions.save(action);
    }
}
