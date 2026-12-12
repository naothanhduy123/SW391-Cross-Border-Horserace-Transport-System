package com.example.racetransport.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthApiIntegrationTest {

    private static final String PASSWORD = "TestPass123";
    private static final String NEW_PASSWORD = "ChangedPass456";

    @Autowired
    private MockMvc mvc;

    @Test
    void publicRegistrationCannotGrantStaffRole() throws Exception {
        String email = newEmail();
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"%s","password":"%s","fullName":"Test Customer",
                 "role":"LOGISTICS_MANAGER","acceptTerms":true}
                """.formatted(email, PASSWORD)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty());

        login(email, PASSWORD).andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"));
    }

    @Test
    void loginTokenIdentifiesCurrentUser() throws Exception {
        String email = newEmail();
        register(email);
        String token = tokenFrom(login(email, PASSWORD).andExpect(status().isOk()));

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    void missingAndMalformedTokensAreUnauthorized() throws Exception {
        mvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void wrongPasswordIsUnauthorized() throws Exception {
        String email = newEmail();
        register(email);

        login(email, "WrongPass123").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void invalidRegistrationReturnsFieldErrors() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"invalid","password":"123","fullName":"","acceptTerms":false}
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors").isNotEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", ",\"acceptTerms\":null", ",\"acceptTerms\":false"})
    void registrationRequiresExplicitConsent(String consentField) throws Exception {
        String email = newEmail();
        String payload = """
                {"email":"%s","password":"%s","fullName":"Test Customer"%s}
                """.formatted(email, PASSWORD, consentField);

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("acceptTerms"));
    }

    @Test
    void changePasswordRequiresCurrentPasswordAndInvalidatesOldCredentials() throws Exception {
        String email = newEmail();
        String token = register(email);

        changePassword(token, "WrongPass123").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
        login(email, PASSWORD).andExpect(status().isOk());

        changePassword(token, PASSWORD).andExpect(status().isOk());
        login(email, PASSWORD).andExpect(status().isUnauthorized());
        login(email, NEW_PASSWORD).andExpect(status().isOk());
    }

    private String register(String email) throws Exception {
        return tokenFrom(mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"%s","password":"%s","fullName":"Test Customer","acceptTerms":true}
                """.formatted(email, PASSWORD))).andExpect(status().isCreated()));
    }

    private ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"%s","password":"%s"}
                """.formatted(email, password)));
    }

    private ResultActions changePassword(String token, String currentPassword) throws Exception {
        return mvc.perform(post("/api/users/me/password").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"currentPassword":"%s","newPassword":"%s"}
                        """.formatted(currentPassword, NEW_PASSWORD)));
    }

    private static String tokenFrom(ResultActions response) throws Exception {
        return JsonPath.read(response.andReturn().getResponse().getContentAsString(), "$.accessToken");
    }

    private static String newEmail() {
        return "test-" + UUID.randomUUID() + "@example.test";
    }
}
