package com.example.racetransport.integration;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.racetransport.compliance.entity.ComplianceCategory;
import com.example.racetransport.compliance.entity.ComplianceRequirement;
import com.example.racetransport.compliance.repository.ComplianceRequirementRepository;
import com.example.racetransport.document.entity.DocumentType;
import com.example.racetransport.user.entity.Role;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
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
class RequestFlowIntegrationTest extends IntegrationTestSupport {

    private static final String PATH = "/api/transportation-requests";

    @Autowired
    private Clock clock;

    private String customer;
    private String specialist;
    private String manager;
    private long horseId;
    private long requestId;

    @BeforeEach
    void createDraft() throws Exception {
        String key = UUID.randomUUID().toString().replace("-", "").substring(0, 15);
        customer = register(key + "@example.test");
        staff("review.specialist@example.test", Role.TRANSPORT_SPECIALIST);
        staff("review.manager@example.test", Role.LOGISTICS_MANAGER);
        specialist = login("review.specialist@example.test");
        manager = login("review.manager@example.test");

        horseId = idOf(mvc.perform(post("/api/horses").header("Authorization", bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"registeredName":"Golden Lotus","microchipNumber":"%s","passportNumber":"VN-%s"}
                                """.formatted(key, key)))
                .andExpect(status().isCreated()));
        requestId = idOf(mvc.perform(post(PATH).header("Authorization", bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"originCountry":"VN","originAddress":"Cu Chi","destinationCountry":"SG",
                                 "destinationAddress":"Kranji","requestedDepartureDate":"%s",
                                 "movementType":"PERMANENT","purpose":"RELOCATION","transportMode":"ROAD_AIR",
                                 "horses":[{"horseId":%d,"stallTypeId":%d,"declaredValue":120000}]}
                                """.formatted(LocalDate.now(clock).plusDays(20), horseId, stallId())))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("DRAFT")));
    }

    @Test
    @Transactional
    void approvedPassportAndComplianceUnlockManagerDecisionAndFinalQuote(
            @Autowired ComplianceRequirementRepository requirements) throws Exception {
        ComplianceRequirement passport = new ComplianceRequirement();
        passport.setCode("IT-PASSPORT");
        passport.setCategory(ComplianceCategory.IDENTIFICATION);
        passport.setDocumentType(DocumentType.HORSE_PASSPORT);
        passport.setTitle("Horse passport");
        passport.setPerHorse(true);
        passport.setEffectiveFrom(LocalDate.now(clock));
        requirements.save(passport);

        act(customer, "submit").andExpect(status().isOk())
                .andExpect(jsonPath("$.compliance.missing").value(1))
                .andExpect(jsonPath("$.estimate.status").value("ESTIMATED"));
        detail(specialist).andExpect(jsonPath("$.allowedActions", hasItems("START_REVIEW", "REQUEST_INFORMATION")));
        act(specialist, "start-review").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNDER_DOCUMENT_REVIEW"));
        long doc = upload("HORSE_PASSPORT");
        act(specialist, "complete-document-review").andExpect(status().isConflict());
        review(customer, doc).andExpect(status().isForbidden());
        review(specialist, doc).andExpect(status().isOk());
        act(specialist, "complete-document-review").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLIANCE_REVIEW"))
                .andExpect(jsonPath("$.allowedActions", hasItem("COMPLETE_COMPLIANCE")));
        act(specialist, "complete-compliance").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_MANAGER_APPROVAL"));
        detail(manager).andExpect(jsonPath("$.allowedActions", hasItems("APPROVE", "REJECT", "REQUEST_INFORMATION")));
        act(specialist, "approve").andExpect(status().isForbidden());

        long lateUpload = upload("VACCINATION_RECORD");
        detail(manager).andExpect(jsonPath("$.allowedActions", not(hasItem("APPROVE"))));
        act(manager, "approve").andExpect(status().isConflict());
        review(specialist, lateUpload).andExpect(status().isOk());
        decision(manager, "approve", "Documents verified").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.approvedAt").isNotEmpty())
                .andExpect(jsonPath("$.history[5].changedByRole").value("LOGISTICS_MANAGER"))
                .andExpect(jsonPath("$.allowedActions", hasItem("BUILD_QUOTE")));
        mvc.perform(post("/api/quotes").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"requestId\":" + requestId + "}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.quoteType").value("FINAL"))
                .andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void missingInformationAndRejectionRequireReasonsAndKeepHistory() throws Exception {
        act(customer, "submit").andExpect(status().isOk());
        decision(customer, "request-information", "More details").andExpect(status().isForbidden());
        decision(specialist, "request-information", "   ").andExpect(status().isBadRequest());
        decision(specialist, "request-information", "Check passport").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INFORMATION_REQUIRED"));
        detail(customer).andExpect(jsonPath("$.lastDecisionNote").value("Check passport"))
                .andExpect(jsonPath("$.allowedActions", hasItems("EDIT", "SUBMIT")));
        act(customer, "submit").andExpect(status().isOk()).andExpect(jsonPath("$.estimate.versionNo").value(2));
        decision(specialist, "reject", "Invalid passport").andExpect(status().isForbidden());
        decision(manager, "reject", "  ").andExpect(status().isBadRequest());
        decision(manager, "reject", "Invalid passport").andExpect(status().isOk());
        detail(customer).andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.history[4].note").value("Invalid passport"))
                .andExpect(jsonPath("$.allowedActions").isEmpty());
        act(customer, "submit").andExpect(status().isConflict());
    }

    @Test
    void cannotSkipReviewOrApproveWithoutRequiredChecklist() throws Exception {
        act(customer, "submit").andExpect(status().isOk());
        act(customer, "start-review").andExpect(status().isForbidden());
        act(manager, "start-review").andExpect(status().isForbidden());
        act(manager, "approve").andExpect(status().isConflict());
        act(specialist, "complete-document-review").andExpect(status().isConflict());
        act(specialist, "start-review").andExpect(status().isOk());
        act(specialist, "complete-document-review").andExpect(status().isOk());
        act(specialist, "complete-compliance").andExpect(status().isConflict());
        detail(specialist).andExpect(jsonPath("$.status").value("COMPLIANCE_REVIEW"))
                .andExpect(jsonPath("$.allowedActions", not(hasItem("COMPLETE_COMPLIANCE"))));
        decision(manager, "request-information", "Add records").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INFORMATION_REQUIRED"));
    }

    private ResultActions detail(String token) throws Exception {
        return mvc.perform(get(PATH + "/{id}", requestId).header("Authorization", bearer(token)))
                .andExpect(status().isOk());
    }

    private ResultActions act(String token, String action) throws Exception {
        return mvc.perform(post(PATH + "/{id}/{action}", requestId, action).header("Authorization", bearer(token)));
    }

    private ResultActions decision(String token, String action, String reason) throws Exception {
        return mvc.perform(post(PATH + "/{id}/{action}", requestId, action).header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"" + reason + "\"}"));
    }

    private long upload(String type) throws Exception {
        MockMultipartFile pdf = new MockMultipartFile("file", "record.pdf", "application/pdf",
                "%PDF-1.4 test".getBytes(StandardCharsets.US_ASCII));
        return idOf(mvc.perform(multipart("/api/documents/upload").file(pdf).header("Authorization", bearer(customer))
                        .param("documentType", type).param("requestId", String.valueOf(requestId))
                        .param("horseId", String.valueOf(horseId))
                        .param("expiryDate", LocalDate.now(clock).plusYears(2).toString()))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.reviewStatus").value("PENDING_REVIEW")));
    }

    private ResultActions review(String token, long docId) throws Exception {
        return mvc.perform(post("/api/documents/{id}/review", docId).header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"APPROVED\"}"));
    }

    private long idOf(ResultActions response) throws Exception {
        Number id = JsonPath.read(response.andReturn().getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }
}
