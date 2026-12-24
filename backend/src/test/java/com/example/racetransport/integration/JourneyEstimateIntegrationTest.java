package com.example.racetransport.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.racetransport.user.entity.Role;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class JourneyEstimateIntegrationTest extends IntegrationTestSupport {
    @Test
    void managerCanEstimateTwoDirectionsButCustomerCannot() throws Exception {
        String email = "pricing-" + UUID.randomUUID() + "@example.test";
        staff(email, Role.LOGISTICS_MANAGER);
        String manager = login(email);
        String customer = register("pricing-" + UUID.randomUUID() + "@example.test");
        String body = """
                {"legs":[{"from":"A","to":"B","distanceKm":100,"pricePerKm":2,"restCost":15,"borderCost":30},
                {"from":"B","to":"A","distanceKm":120,"pricePerKm":3,"restCost":10,"borderCost":20}]}
                """;
        mvc.perform(post("/api/quotes/journey-estimate").header("Authorization", bearer(manager)).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.legs.length()").value(2)).andExpect(jsonPath("$.total").value(635));
        mvc.perform(post("/api/quotes/journey-estimate").header("Authorization", bearer(customer)).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/quotes/journey-estimate").header("Authorization", bearer(manager)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"legs\":[{\"from\":\"A\",\"to\":\"B\",\"distanceKm\":-1,\"pricePerKm\":2,\"restCost\":0,\"borderCost\":0}]}"))
                .andExpect(status().isBadRequest());
    }
}
