package com.example.racetransport.integration;

import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.racetransport.transportationrequest.entity.RequestStatus;
import com.example.racetransport.transportationrequest.repository.TransportationRequestRepository;
import com.example.racetransport.user.entity.Role;
import com.jayway.jsonpath.JsonPath;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RequestCrudIntegrationTest extends IntegrationTestSupport {

    private static final String PATH = "/api/transportation-requests";

    @Autowired
    private TransportationRequestRepository requests;

    @Autowired
    private Clock clock;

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
                .andExpect(jsonPath("$.allowedActions", hasItems("EDIT", "UPLOAD_DOCUMENT")))
                .andExpect(jsonPath("$.allowedActions", not(hasItem("SUBMIT"))))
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
    void archivedRequestIsHiddenFromListsAndCannotBeEdited() throws Exception {
        String token = register(email());
        long horseId = createHorse(token);
        long id = createDraft(token, horseId);
        var request = requests.findById(id).orElseThrow();
        request.setArchived(true);
        requests.save(request);

        mvc.perform(get(PATH).header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        update(token, id, payload("PERMANENT", null, horse(horseId, "500")))
                .andExpect(status().isConflict());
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
