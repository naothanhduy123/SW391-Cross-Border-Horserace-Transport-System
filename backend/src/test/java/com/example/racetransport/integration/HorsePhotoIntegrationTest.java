package com.example.racetransport.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HorsePhotoIntegrationTest extends IntegrationTestSupport {
    @Test
    void ownerUploadsImageAndOtherCustomerCannotAccessIt() throws Exception {
        String owner = register("photo-" + UUID.randomUUID() + "@example.test");
        String stranger = register("photo-" + UUID.randomUUID() + "@example.test");
        String chip = UUID.randomUUID().toString().replace("-", "").substring(0, 15);
        String horse = mvc.perform(post("/api/horses").header("Authorization", bearer(owner))
                .contentType(MediaType.APPLICATION_JSON).content("{\"registeredName\":\"Horse\",\"microchipNumber\":\"" + chip + "\",\"passportNumber\":\"" + chip + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int id = ((Number) JsonPath.read(horse, "$.id")).intValue();
        MockMultipartFile image = new MockMultipartFile("file", "horse.png", "image/png",
                new byte[]{(byte) 137, 80, 78, 71, 13, 10, 26, 10, 0});
        String photo = mvc.perform(multipart("/api/horses/{id}/photos", id).file(image).header("Authorization", bearer(owner)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        int photoId = ((Number) JsonPath.read(photo, "$.id")).intValue();
        mvc.perform(get("/api/horses/{id}/photos/{photoId}", id, photoId).header("Authorization", bearer(owner)))
                .andExpect(status().isOk());
        mvc.perform(get("/api/horses/{id}/photos/{photoId}", id, photoId).header("Authorization", bearer(stranger)))
                .andExpect(status().isForbidden());
        mvc.perform(multipart("/api/horses/{id}/photos", id).file(image).header("Authorization", bearer(stranger)))
                .andExpect(status().isForbidden());
    }
}
