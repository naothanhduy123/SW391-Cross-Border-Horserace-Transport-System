package com.example.racetransport.transportationrequest;

import static com.example.racetransport.transportationrequest.entity.RequestStatus.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.example.racetransport.common.exception.InvalidStateException;
import com.example.racetransport.transportationrequest.entity.RequestStatus;
import com.example.racetransport.transportationrequest.entity.RequestStatusHistory;
import com.example.racetransport.transportationrequest.entity.TransportationRequest;
import com.example.racetransport.transportationrequest.repository.RequestStatusHistoryRepository;
import com.example.racetransport.transportationrequest.service.RequestWorkflow;
import com.example.racetransport.user.entity.AppUser;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

class RequestWorkflowTest {

    private static final Map<RequestStatus, Set<RequestStatus>> ALLOWED = Map.ofEntries(
            Map.entry(DRAFT, Set.of(SUBMITTED, CANCELLED)),
            Map.entry(SUBMITTED, Set.of(UNDER_DOCUMENT_REVIEW, INFORMATION_REQUIRED, REJECTED, CANCELLED)),
            Map.entry(UNDER_DOCUMENT_REVIEW, Set.of(COMPLIANCE_REVIEW, INFORMATION_REQUIRED, REJECTED, CANCELLED)),
            Map.entry(INFORMATION_REQUIRED, Set.of(SUBMITTED, REJECTED, CANCELLED)),
            Map.entry(COMPLIANCE_REVIEW, Set.of(PENDING_MANAGER_APPROVAL, INFORMATION_REQUIRED, REJECTED, CANCELLED)),
            Map.entry(PENDING_MANAGER_APPROVAL, Set.of(APPROVED, REJECTED, INFORMATION_REQUIRED, CANCELLED)),
            Map.entry(APPROVED, Set.of(QUOTE_SENT, CANCELLED)),
            Map.entry(QUOTE_SENT, Set.of(QUOTE_SENT, QUOTE_ACCEPTED, QUOTE_REJECTED, CANCELLED)),
            Map.entry(QUOTE_REJECTED, Set.of(QUOTE_SENT, CANCELLED)),
            Map.entry(QUOTE_ACCEPTED, Set.of(READY_FOR_PLANNING)),
            Map.entry(READY_FOR_PLANNING, Set.of(TRIP_PLANNED)),
            Map.entry(TRIP_PLANNED, Set.of(TRIP_PLANNED, COMPLETED, READY_FOR_PLANNING)));

    private final Clock clock = Clock.fixed(Instant.parse("2026-10-09T03:15:30Z"), ZoneId.of("Asia/Ho_Chi_Minh"));
    private final RequestStatusHistoryRepository history = mock(RequestStatusHistoryRepository.class);
    private final RequestWorkflow workflow = new RequestWorkflow(history, clock);
    private final AppUser actor = new AppUser();

    static Stream<Arguments> statusPairs() {
        return Arrays.stream(RequestStatus.values()).flatMap(from -> Arrays.stream(RequestStatus.values())
                .map(to -> Arguments.of(from, to, ALLOWED.getOrDefault(from, Set.of()).contains(to))));
    }

    @ParameterizedTest(name = "{0} -> {1}: allowed={2}")
    @MethodSource("statusPairs")
    void enforcesAllDocumentedTransitions(RequestStatus from, RequestStatus to, boolean allowed) {
        TransportationRequest request = new TransportationRequest();
        request.setRequestNumber("REQ-2026-0001");
        request.setStatus(from);

        assertEquals(allowed, RequestWorkflow.canTransition(from, to));
        if (!allowed) {
            InvalidStateException exception = assertThrows(InvalidStateException.class,
                    () -> workflow.transition(request, to, actor, "Decision"));
            assertEquals(HttpStatus.CONFLICT, exception.getStatus());
            assertEquals("INVALID_STATE", exception.getCode());
            assertEquals(from, request.getStatus());
            assertNull(request.getSubmittedAt());
            assertNull(request.getApprovedAt());
            assertNull(request.getCompletedAt());
            verifyNoInteractions(history);
            return;
        }

        workflow.transition(request, to, actor, "Decision");

        LocalDateTime now = LocalDateTime.now(clock);
        assertEquals(to, request.getStatus());
        assertEquals(to == SUBMITTED ? now : null, request.getSubmittedAt());
        assertEquals(to == APPROVED ? now : null, request.getApprovedAt());
        assertEquals(to == COMPLETED ? now : null, request.getCompletedAt());
        assertHistory(request, from, to, "Decision");
    }

    @Test
    void creationRecordsInitialStatus() {
        TransportationRequest request = new TransportationRequest();
        request.setStatus(DRAFT);

        workflow.recordCreation(request, actor);

        assertHistory(request, null, DRAFT, "Tạo yêu cầu");
    }

    private void assertHistory(TransportationRequest request, RequestStatus from, RequestStatus to, String note) {
        ArgumentCaptor<RequestStatusHistory> saved = ArgumentCaptor.forClass(RequestStatusHistory.class);
        verify(history).save(saved.capture());
        RequestStatusHistory entry = saved.getValue();
        assertSame(request, entry.getRequest());
        assertEquals(from, entry.getFromStatus());
        assertEquals(to, entry.getToStatus());
        assertSame(actor, entry.getChangedBy());
        assertEquals(note, entry.getNote());
        assertEquals(LocalDateTime.now(clock), entry.getChangedAt());
    }
}
