package com.example.racetransport.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.racetransport.security.JwtService;
import com.example.racetransport.security.UserPrincipal;
import com.example.racetransport.user.entity.AppUser;
import com.example.racetransport.user.entity.Role;
import com.example.racetransport.user.repository.AppUserRepository;
import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccessControlIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AppUserRepository users;

    @Autowired
    private PasswordEncoder encoder;

    @Autowired
    private JwtService jwtService;

    @Test
    void customerCannotViewOrUpdateAnotherCustomersHorse() throws Exception {
        String owner = bearer(Role.CUSTOMER);
        String stranger = bearer(Role.CUSTOMER);
        String horse = newHorse();
        String response = mvc.perform(post("/api/horses").header("Authorization", owner)
                        .contentType(MediaType.APPLICATION_JSON).content(horse))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Number horseId = JsonPath.read(response, "$.id");
        String detail = "/api/horses/" + horseId;

        mvc.perform(get(detail).header("Authorization", owner)).andExpect(status().isOk());
        mvc.perform(get(detail).header("Authorization", stranger)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mvc.perform(put(detail).header("Authorization", stranger).contentType(MediaType.APPLICATION_JSON).content(horse))
                .andExpect(status().isForbidden());
    }

    @Test
    void staffCannotUseCustomerOnlyApi() throws Exception {
        String manager = bearer(Role.LOGISTICS_MANAGER);

        mvc.perform(get("/api/customers/me").header("Authorization", manager))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mvc.perform(post("/api/horses").header("Authorization", manager)
                        .contentType(MediaType.APPLICATION_JSON).content(newHorse()))
                .andExpect(status().isForbidden());
    }

    @Test
    void driverCannotListHorsesButManagerCan() throws Exception {
        mvc.perform(get("/api/horses").header("Authorization", bearer(Role.DRIVER_ESCORT)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/horses").header("Authorization", bearer(Role.LOGISTICS_MANAGER)))
                .andExpect(status().isOk());
    }

    private String bearer(Role role) {
        AppUser user = new AppUser();
        user.setEmail("access-" + UUID.randomUUID() + "@example.test");
        user.setFullName("Access Control Test");
        user.setPasswordHash(encoder.encode("TestPass123"));
        user.setRole(role);
        return "Bearer " + jwtService.generateToken(UserPrincipal.from(users.save(user)));
    }

    private static String newHorse() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 15);
        return """
                {"registeredName":"Test Horse","microchipNumber":"%s","passportNumber":"VN-%s"}
                """.formatted(suffix, suffix);
    }
}
