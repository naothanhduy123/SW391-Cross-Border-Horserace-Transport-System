package com.example.racetransport.integration;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.racetransport.compliance.entity.ComplianceCategory;
import com.example.racetransport.compliance.entity.ComplianceRequirement;
import com.example.racetransport.compliance.repository.ComplianceRequirementRepository;
import com.example.racetransport.document.entity.DocumentType;
import com.example.racetransport.quotation.entity.Quote;
import com.example.racetransport.quotation.entity.QuoteStatus;
import com.example.racetransport.quotation.entity.QuoteType;
import com.example.racetransport.quotation.repository.QuoteRepository;
import com.example.racetransport.transportationrequest.entity.RequestStatus;
import com.example.racetransport.transportationrequest.repository.TransportationRequestRepository;
import com.example.racetransport.user.entity.Role;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RequestCrudIntegrationTest extends IntegrationTestSupport {

    private static final String PATH = "/api/transportation-requests";

    @Autowired
    private TransportationRequestRepository requests;

    @Autowired
    private Clock clock;

    @Autowired
    private QuoteRepository quotes;

    @Test
    void createDraftGeneratesCodeAndRecordsHorsesAndHistory() throws Exception {
        String token = register(email());
        long firstHorse = createHorse(token);
        long secondHorse = createHorse(token);
        String horses = horse(firstHorse, "1200.25") + "," + horse(secondHorse, "300.00");

        String response = create(token, payload("PERMANENT", null, horses)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.declaredValueTotal").value(1500.25))
                .andExpect(jsonPath("$.horses.length()").value(2))
                .andExpect(jsonPath("$.history[0].toStatus").value("DRAFT"))
                .andExpect(jsonPath("$.allowedActions", hasItems("EDIT", "SUBMIT", "UPLOAD_DOCUMENT", "CANCEL")))
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(response, "$.id");
        String code = JsonPath.read(response, "$.requestNumber");
        assertTrue(code.matches("REQ-\\d{4}-\\d{4,}"));

        mvc.perform(get(PATH + "/" + id).header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.requestNumber").value(code))
                .andExpect(jsonPath("$.horses.length()").value(2));
        mvc.perform(get(PATH).param("q", code).header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].horseCount").value(2));
    }

    @Test
    void updateReplacesHorsesOnlyForEditableRequests() throws Exception {
        String token = register(email());
        long firstHorse = createHorse(token);
        long secondHorse = createHorse(token);
        long id = createDraft(token, firstHorse);
        String changed = payload("PERMANENT", null, horse(secondHorse, "700.25"));

        update(token, id, changed).andExpect(status().isOk())
                .andExpect(jsonPath("$.horses.length()").value(1))
                .andExpect(jsonPath("$.horses[0].horseId").value(secondHorse))
                .andExpect(jsonPath("$.declaredValueTotal").value(700.25));
        setStatus(id, RequestStatus.INFORMATION_REQUIRED);
        update(token, id, changed).andExpect(status().isOk());

        setStatus(id, RequestStatus.SUBMITTED);
        update(token, id, changed).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATE"));
    }

    @Test
    void customerCannotReadOrModifyAnotherCustomersRequestOrHorse() throws Exception {
        String owner = register(email());
        String stranger = register(email());
        long horseId = createHorse(owner);
        long id = createDraft(owner, horseId);
        String data = payload("PERMANENT", null, horse(horseId, "500"));

        mvc.perform(get(PATH + "/" + id).header("Authorization", bearer(stranger)))
                .andExpect(status().isForbidden());
        mvc.perform(get(PATH).header("Authorization", bearer(stranger)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        update(stranger, id, data).andExpect(status().isForbidden());
        create(stranger, data).andExpect(status().isForbidden());
    }

    @Test
    void invalidReplacementKeepsOriginalHorsesAndDeclaredValue() throws Exception {
        String owner = register(email());
        String stranger = register(email());
        long originalHorse = createHorse(owner);
        long foreignHorse = createHorse(stranger);
        long requestId = createDraft(owner, originalHorse);

        update(owner, requestId, payload("PERMANENT", null, horse(foreignHorse, "900")))
                .andExpect(status().isForbidden());

        mvc.perform(get(PATH + "/" + requestId).header("Authorization", bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.horses.length()").value(1))
                .andExpect(jsonPath("$.horses[0].horseId").value(originalHorse))
                .andExpect(jsonPath("$.declaredValueTotal").value(500));
    }

    @Test
    void staffCannotBrowseDraftsEvenWithExplicitStatusFilter() throws Exception {
        String owner = register(email());
        long id = createDraft(owner, createHorse(owner));
        String managerEmail = email();
        staff(managerEmail, Role.LOGISTICS_MANAGER);
        String manager = login(managerEmail);
        String driverEmail = email();
        staff(driverEmail, Role.DRIVER_ESCORT);
        String driver = login(driverEmail);

        mvc.perform(get(PATH).param("status", "DRAFT").header("Authorization", bearer(manager)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get(PATH + "/" + id).header("Authorization", bearer(manager)))
                .andExpect(status().isForbidden());
        setStatus(id, RequestStatus.SUBMITTED);
        mvc.perform(get(PATH + "/" + id).header("Authorization", bearer(manager)))
                .andExpect(status().isOk());
        mvc.perform(get(PATH).header("Authorization", bearer(driver))).andExpect(status().isForbidden());
        mvc.perform(get(PATH + "/" + id).header("Authorization", bearer(driver)))
                .andExpect(status().isForbidden());
    }

    @Test
    void rejectsInvalidMovementAndDuplicateHorses() throws Exception {
        String token = register(email());
        long id = createHorse(token);
        String horse = horse(id, "500");

        create(token, payload("TEMPORARY", null, horse)).andExpect(status().isBadRequest());
        create(token, payload("PERMANENT", null, horse + "," + horse)).andExpect(status().isBadRequest());
        create(token, payload("PERMANENT", null, "null")).andExpect(status().isBadRequest());
        create(token, payload("TEMPORARY", LocalDate.now(clock).plusDays(12), horse))
                .andExpect(status().isCreated());
    }

    @Test
    void archiveDraftKeepsHistoryButReleasesHorseAndBlocksFurtherChanges() throws Exception {
        String token = register(email());
        long horseId = createHorse(token);
        long id = createDraft(token, horseId);

        mvc.perform(delete("/api/horses/{id}", horseId).header("Authorization", bearer(token)))
                .andExpect(status().isConflict());
        archive(token, id).andExpect(status().isOk()).andExpect(jsonPath("$.archived").value(true));
        assertNotNull(requests.findById(id).orElseThrow().getArchivedAt());
        archive(token, id).andExpect(status().isConflict());
        mvc.perform(get(PATH).header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get(PATH + "/{id}", id).header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.allowedActions").isEmpty())
                .andExpect(jsonPath("$.history[0].toStatus").value("DRAFT"))
                .andExpect(jsonPath("$.horses[0].horseId").value(horseId));
        update(token, id, payload("PERMANENT", null, horse(horseId, "500")))
                .andExpect(status().isConflict());
        MockMultipartFile file = new MockMultipartFile("file", "record.pdf", "application/pdf", new byte[]{1});
        mvc.perform(multipart("/api/documents/upload").file(file).header("Authorization", bearer(token))
                        .param("documentType", "HORSE_PASSPORT").param("requestId", String.valueOf(id)))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/horses/{id}", horseId).header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ARCHIVED"));
    }

    @Test
    void archiveChecksOwnershipRoleAndStatus() throws Exception {
        String owner = register(email());
        String managerEmail = email();
        staff(managerEmail, Role.LOGISTICS_MANAGER);
        String manager = login(managerEmail);
        long id = createDraft(owner, createHorse(owner));
        archive(register(email()), id).andExpect(status().isForbidden());
        archive(manager, id).andExpect(status().isForbidden());

        action(owner, id, "submit").andExpect(status().isOk());
        archive(owner, id).andExpect(status().isConflict());
        archive(manager, id).andExpect(status().isConflict());
        action(owner, id, "cancel").andExpect(status().isOk());
        archive(owner, id).andExpect(status().isOk());

        long completed = createDraft(owner, createHorse(owner));
        setStatus(completed, RequestStatus.COMPLETED);
        archive(owner, completed).andExpect(status().isConflict());
        archive(manager, completed).andExpect(status().isOk());
        assertEquals(RequestStatus.COMPLETED, requests.findById(completed).orElseThrow().getStatus());
    }

    @Test
    void bulkArchiveRequiresManagerAndNonNegativeAge() throws Exception {
        String owner = register(email());
        String managerEmail = email();
        staff(managerEmail, Role.LOGISTICS_MANAGER);
        String manager = login(managerEmail);
        long id = createDraft(owner, createHorse(owner));
        action(owner, id, "cancel").andExpect(status().isOk());

        mvc.perform(post(PATH + "/archive-finished").header("Authorization", bearer(owner)))
                .andExpect(status().isForbidden());
        mvc.perform(post(PATH + "/archive-finished").param("olderThanDays", "-1")
                        .header("Authorization", bearer(manager)))
                .andExpect(status().isBadRequest());
        assertFalse(requests.findById(id).orElseThrow().getArchived());
    }

    @Test
    @Transactional
    void bulkArchiveOnlyCountsEligibleRequestsOnce(@Autowired EntityManager entityManager) throws Exception {
        String managerEmail = email();
        staff(managerEmail, Role.LOGISTICS_MANAGER);
        String manager = login(managerEmail);
        String owner = register(email());
        long horse = createHorse(owner);
        // Dọn dữ liệu các test trước trong giao dịch tự rollback để đếm riêng các yêu cầu bên dưới.
        mvc.perform(post(PATH + "/archive-finished").header("Authorization", bearer(manager)))
                .andExpect(status().isOk());
        long old = createDraft(owner, horse);
        long recent = createDraft(owner, horse);
        long rejected = createDraft(owner, horse);
        long active = createDraft(owner, horse);
        long draft = createDraft(owner, horse);
        setStatus(old, RequestStatus.COMPLETED);
        setStatus(recent, RequestStatus.CANCELLED);
        setStatus(rejected, RequestStatus.REJECTED);
        setStatus(active, RequestStatus.SUBMITTED);
        entityManager.flush();
        entityManager.createQuery("update TransportationRequest r set r.updatedAt = :date where r.id = :id")
                .setParameter("date", LocalDateTime.now(clock).minusDays(10))
                .setParameter("id", old).executeUpdate();
        entityManager.clear();

        mvc.perform(post(PATH + "/archive-finished").param("olderThanDays", "7")
                        .header("Authorization", bearer(manager)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.archived").value(1));
        assertNotNull(requests.findById(old).orElseThrow().getArchivedAt());
        mvc.perform(post(PATH + "/archive-finished").header("Authorization", bearer(manager)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.archived").value(2));
        mvc.perform(post(PATH + "/archive-finished").param("olderThanDays", "0")
                        .header("Authorization", bearer(manager)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.archived").value(0));
        mvc.perform(get(PATH).header("Authorization", bearer(owner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[*].id", hasItems((int) active, (int) draft)));
    }

    @Test
    @Transactional
    void submitAndResubmitRefreshEstimateWithoutDuplicatingChecklist(
            @Autowired ComplianceRequirementRepository requirements) throws Exception {
        ComplianceRequirement passport = new ComplianceRequirement();
        passport.setCode("TEST-PASSPORT");
        passport.setTitle("Horse passport");
        passport.setCategory(ComplianceCategory.IDENTIFICATION);
        passport.setDocumentType(DocumentType.HORSE_PASSPORT);
        passport.setPerHorse(true);
        passport.setEffectiveFrom(LocalDate.now(clock));
        requirements.save(passport);
        String specialistEmail = email();
        staff(specialistEmail, Role.TRANSPORT_SPECIALIST);
        String owner = register(email());
        long id = createDraft(owner, createHorse(owner));

        action(owner, id, "submit").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.submittedAt").isNotEmpty())
                .andExpect(jsonPath("$.history[1].toStatus").value("SUBMITTED"))
                .andExpect(jsonPath("$.compliance.missing").value(1))
                .andExpect(jsonPath("$.estimate.versionNo").value(1))
                .andExpect(jsonPath("$.allowedActions", not(hasItem("SUBMIT"))))
                .andExpect(jsonPath("$.allowedActions", hasItem("CANCEL")));
        mvc.perform(get("/api/notifications").header("Authorization", bearer(login(specialistEmail))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].referenceId").value(id))
                .andExpect(jsonPath("$.content[0].type").value("ACTION_REQUIRED"));

        setStatus(id, RequestStatus.INFORMATION_REQUIRED);
        action(owner, id, "submit").andExpect(status().isOk())
                .andExpect(jsonPath("$.compliance.total").value(1))
                .andExpect(jsonPath("$.estimate.versionNo").value(2));
        assertEquals(QuoteStatus.SUPERSEDED, quotes.findByRequestIdOrderByVersionNoDesc(id).get(1).getStatus());
    }

    @Test
    void onlyOwnerSubmitsAndManagerCanCancelAfterSubmission() throws Exception {
        String owner = register(email());
        String stranger = register(email());
        String managerEmail = email();
        staff(managerEmail, Role.LOGISTICS_MANAGER);
        String manager = login(managerEmail);
        long id = createDraft(owner, createHorse(owner));

        action(stranger, id, "submit").andExpect(status().isForbidden());
        action(stranger, id, "cancel").andExpect(status().isForbidden());
        action(manager, id, "submit").andExpect(status().isForbidden());
        action(manager, id, "cancel").andExpect(status().isForbidden());
        action(owner, id, "submit").andExpect(status().isOk());
        action(owner, id, "submit").andExpect(status().isConflict());
        assertEquals(1, quotes.findByRequestIdOrderByVersionNoDesc(id).size());
        mvc.perform(post(PATH + "/{id}/cancel", id).header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"Route unavailable\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.history[2].changedByRole").value("LOGISTICS_MANAGER"))
                .andExpect(jsonPath("$.history[2].note").value("Route unavailable"))
                .andExpect(jsonPath("$.lastDecisionNote").value("Route unavailable"))
                .andExpect(jsonPath("$.allowedActions").isEmpty());
        action(owner, id, "cancel").andExpect(status().isConflict());
        mvc.perform(get("/api/notifications").header("Authorization", bearer(owner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].referenceId").value(id))
                .andExpect(jsonPath("$.content[0].type").value("WARNING"));
    }

    @Test
    void customerCancellationClosesSentQuoteButCannotFollowAcceptance() throws Exception {
        String owner = register(email());
        long id = createDraft(owner, createHorse(owner));
        action(owner, id, "submit").andExpect(status().isOk());
        setStatus(id, RequestStatus.QUOTE_SENT);
        var request = requests.findById(id).orElseThrow();
        Quote sent = new Quote();
        sent.setRequest(request);
        sent.setQuoteNumber("TEST-" + id);
        sent.setVersionNo(2);
        sent.setQuoteType(QuoteType.FINAL);
        sent.setStatus(QuoteStatus.SENT);
        sent.setCreatedBy(request.getCustomer());
        quotes.save(sent);

        action(owner, id, "cancel").andExpect(status().isOk())
                .andExpect(jsonPath("$.history[2].toStatus").value("CANCELLED"))
                .andExpect(jsonPath("$.lastDecisionNote").value("Hủy yêu cầu"));
        assertEquals(QuoteStatus.SUPERSEDED, quotes.findById(sent.getId()).orElseThrow().getStatus());
        long accepted = createDraft(owner, createHorse(owner));
        setStatus(accepted, RequestStatus.QUOTE_ACCEPTED);
        action(owner, accepted, "cancel").andExpect(status().isConflict());
        assertEquals(RequestStatus.QUOTE_ACCEPTED, requests.findById(accepted).orElseThrow().getStatus());
    }

    @Test
    void expiredDepartureAndArchivedDraftCannotBeSubmitted() throws Exception {
        String owner = register(email());
        long id = createDraft(owner, createHorse(owner));
        var request = requests.findById(id).orElseThrow();
        request.setRequestedDepartureDate(LocalDate.now(clock).minusDays(1));
        request = requests.save(request);
        action(owner, id, "submit").andExpect(status().isConflict());
        request.setRequestedDepartureDate(LocalDate.now(clock).plusDays(1));
        request.setArchived(true);
        requests.save(request);
        action(owner, id, "submit").andExpect(status().isConflict());
        action(owner, id, "cancel").andExpect(status().isConflict());
        assertTrue(quotes.findByRequestIdOrderByVersionNoDesc(id).isEmpty());
        assertEquals(RequestStatus.DRAFT, requests.findById(id).orElseThrow().getStatus());
    }

    private ResultActions archive(String token, long id) throws Exception {
        return mvc.perform(delete(PATH + "/{id}", id).header("Authorization", bearer(token)));
    }

    private ResultActions action(String token, long id, String name) throws Exception {
        return mvc.perform(post(PATH + "/{id}/{action}", id, name).header("Authorization", bearer(token)));
    }

    private long createHorse(String token) throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 15);
        String response = mvc.perform(post("/api/horses").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"registeredName":"Test Horse","microchipNumber":"%s","passportNumber":"VN-%s"}
                                """.formatted(suffix, suffix)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(response, "$.id");
        return id.longValue();
    }

    private long createDraft(String token, long horseId) throws Exception {
        String response = create(token, payload("PERMANENT", null, horse(horseId, "500")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(response, "$.id");
        return id.longValue();
    }

    private ResultActions create(String token, String data) throws Exception {
        return mvc.perform(post(PATH).header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(data));
    }

    private ResultActions update(String token, long id, String data) throws Exception {
        return mvc.perform(put(PATH + "/" + id).header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(data));
    }

    private void setStatus(long id, RequestStatus status) {
        var request = requests.findById(id).orElseThrow();
        request.setStatus(status);
        requests.save(request);
    }

    private String horse(long horseId, String value) {
        return "{\"horseId\":%d,\"stallTypeId\":%d,\"declaredValue\":%s}".formatted(horseId, stallId(), value);
    }

    private String payload(String movementType, LocalDate returnDate, String horses) {
        return """
                {"originCountry":"VN","originAddress":"Ho Chi Minh City","destinationCountry":"TH",
                 "destinationAddress":"Bangkok","requestedDepartureDate":"%s","returnDate":%s,
                 "movementType":"%s","purpose":"RACING","transportMode":"ROAD","horses":[%s]}
                """.formatted(LocalDate.now(clock).plusDays(5), returnDate == null ? "null" : "\"" + returnDate + "\"",
                movementType, horses);
    }

    private static String email() {
        return "request-" + UUID.randomUUID() + "@example.test";
    }
}
