package ru.skypro.homework;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import ru.skypro.homework.repository.AdRepository;
import ru.skypro.homework.repository.CommentRepository;
import ru.skypro.homework.repository.UserRepository;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecurityAndApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdRepository adRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Test
    void shouldRegisterLoginAndProtectPrivateEndpoints() throws Exception {
        mockMvc.perform(get("/ads"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(0));

        mockMvc.perform(get("/users/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/ads/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(multipart("/ads")
                        .file(jsonPart("properties", Map.of(
                                "title", "Unauthorized ad",
                                "price", 100,
                                "description", "Should not be created")))
                        .file(imagePart("image.png")))
                .andExpect(status().isUnauthorized());

        register("user@example.com", "password123", "Ivan", "Ivanov", "USER")
                .andExpect(status().isCreated());
        register("user@example.com", "password123", "Ivan", "Ivanov", "USER")
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", "user@example.com", "password", "wrongpass"))))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", "user@example.com", "password", "password123"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/users/me").header(HttpHeaders.AUTHORIZATION, basic("user@example.com", "password123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("user@example.com"))
                .andExpect(jsonPath("$.firstName").value("Ivan"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.password").doesNotExist());

        mockMvc.perform(get("/ads/me").header(HttpHeaders.AUTHORIZATION, basic("user@example.com", "password123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(0));

        assertTrue(userRepository.existsByEmail("user@example.com"));
    }

    @Test
    void shouldAllowOwnerAndAdminToModifyAdsAndComments() throws Exception {
        register("owner@example.com", "password123", "Owner", "Petrov", "USER").andExpect(status().isCreated());
        register("stranger@example.com", "password123", "Stranger", "Sidorov", "USER").andExpect(status().isCreated());
        register("admin@example.com", "password123", "Admin", "Adminov", "ADMIN").andExpect(status().isCreated());

        String ownerAuth = basic("owner@example.com", "password123");
        String strangerAuth = basic("stranger@example.com", "password123");
        String adminAuth = basic("admin@example.com", "password123");

        MvcResult addAdResult = mockMvc.perform(multipart("/ads")
                        .file(jsonPart("properties", Map.of(
                                "title", "Selling a bike",
                                "price", 15000,
                                "description", "Mountain bike in good condition")))
                        .file(imagePart("bike.png"))
                        .header(HttpHeaders.AUTHORIZATION, ownerAuth))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Selling a bike"))
                .andExpect(jsonPath("$.price").value(15000))
                .andExpect(jsonPath("$.author").isNumber())
                .andExpect(jsonPath("$.image").value(org.hamcrest.Matchers.startsWith("/images/")))
                .andReturn();
        int adId = readJson(addAdResult).get("pk").asInt();

        assertEquals(1, adRepository.count());
        mockMvc.perform(get("/ads"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1))
                .andExpect(jsonPath("$.results[0].pk").value(adId));

        mockMvc.perform(get("/ads/{id}", adId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pk").value(adId))
                .andExpect(jsonPath("$.title").value("Selling a bike"))
                .andExpect(jsonPath("$.email").value("owner@example.com"))
                .andExpect(jsonPath("$.authorFirstName").value("Owner"));

        mockMvc.perform(patch("/ads/{id}", adId)
                        .header(HttpHeaders.AUTHORIZATION, strangerAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", "Hacked title", "price", 1))))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/ads/{id}", adId)
                        .header(HttpHeaders.AUTHORIZATION, strangerAuth))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/ads/{id}", adId)
                        .header(HttpHeaders.AUTHORIZATION, ownerAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", "Selling a road bike", "price", 17000))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Selling a road bike"))
                .andExpect(jsonPath("$.price").value(17000));

        MvcResult updateImageResult = mockMvc.perform(multipart("/ads/{id}/image", adId)
                        .file(imagePart("new-bike.png"))
                        .with(request -> {
                            request.setMethod("PATCH");
                            return request;
                        })
                        .header(HttpHeaders.AUTHORIZATION, ownerAuth))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_OCTET_STREAM))
                .andReturn();
        assertTrue(updateImageResult.getResponse().getContentAsByteArray().length > 0);

        MvcResult addCommentResult = mockMvc.perform(post("/ads/{id}/comments", adId)
                        .header(HttpHeaders.AUTHORIZATION, strangerAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("text", "Is the price negotiable?"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Is the price negotiable?"))
                .andExpect(jsonPath("$.authorFirstName").value("Stranger"))
                .andReturn();
        int commentId = readJson(addCommentResult).get("pk").asInt();

        mockMvc.perform(get("/ads/{id}/comments", adId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1));

        mockMvc.perform(patch("/ads/{adId}/comments/{commentId}", adId, commentId)
                        .header(HttpHeaders.AUTHORIZATION, ownerAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("text", "Owner tries to edit a comment"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/ads/{adId}/comments/{commentId}", adId, commentId)
                        .header(HttpHeaders.AUTHORIZATION, ownerAuth))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/ads/{adId}/comments/{commentId}", adId, commentId)
                        .header(HttpHeaders.AUTHORIZATION, strangerAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("text", "Yes, we can negotiate"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Yes, we can negotiate"));

        mockMvc.perform(patch("/ads/{id}", adId)
                        .header(HttpHeaders.AUTHORIZATION, adminAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("price", 16000))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(16000));

        mockMvc.perform(delete("/ads/{adId}/comments/{commentId}", adId, commentId)
                        .header(HttpHeaders.AUTHORIZATION, adminAuth))
                .andExpect(status().isOk());
        assertEquals(0, commentRepository.countByAdId(adId));

        mockMvc.perform(post("/ads/{id}/comments", adId)
                        .header(HttpHeaders.AUTHORIZATION, strangerAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("text", "One more comment here"))))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/ads/{id}", adId)
                        .header(HttpHeaders.AUTHORIZATION, adminAuth))
                .andExpect(status().isNoContent());
        assertEquals(0, adRepository.count());
        assertEquals(0, commentRepository.count());
        mockMvc.perform(get("/ads/{id}", adId))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldUpdateCurrentUserProfileAndPassword() throws Exception {
        register("profile@example.com", "password123", "Petr", "Smirnov", "USER").andExpect(status().isCreated());
        String oldAuth = basic("profile@example.com", "password123");
        String newAuth = basic("profile@example.com", "newpassword123");

        mockMvc.perform(patch("/users/me")
                        .header(HttpHeaders.AUTHORIZATION, oldAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "firstName", "Petr",
                                "lastName", "Petrov",
                                "phone", "+79991112233"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lastName").value("Petrov"))
                .andExpect(jsonPath("$.phone").value("+79991112233"));

        mockMvc.perform(multipart("/users/me/image")
                        .file(imagePart("avatar.png"))
                        .with(request -> {
                            request.setMethod("PATCH");
                            return request;
                        })
                        .header(HttpHeaders.AUTHORIZATION, oldAuth))
                .andExpect(status().isOk());

        mockMvc.perform(get("/users/me").header(HttpHeaders.AUTHORIZATION, oldAuth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lastName").value("Petrov"))
                .andExpect(jsonPath("$.image").value(org.hamcrest.Matchers.startsWith("/images/")));

        mockMvc.perform(post("/users/set_password")
                        .header(HttpHeaders.AUTHORIZATION, oldAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "currentPassword", "wrongpassword",
                                "newPassword", "newpassword123"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/users/set_password")
                        .header(HttpHeaders.AUTHORIZATION, oldAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "currentPassword", "password123",
                                "newPassword", "newpassword123"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/users/me").header(HttpHeaders.AUTHORIZATION, oldAuth))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/users/me").header(HttpHeaders.AUTHORIZATION, newAuth))
                .andExpect(status().isOk());
        mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", "profile@example.com", "password", "password123"))))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", "profile@example.com", "password", "newpassword123"))))
                .andExpect(status().isOk());
    }

    private org.springframework.test.web.servlet.ResultActions register(String email,
                                                                         String password,
                                                                         String firstName,
                                                                         String lastName,
                                                                         String role) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("username", email);
        body.put("password", password);
        body.put("firstName", firstName);
        body.put("lastName", lastName);
        body.put("phone", "+79990000000");
        body.put("role", role);
        return mockMvc.perform(post("/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(body)));
    }

    private MockMultipartFile jsonPart(String name, Object value) throws Exception {
        return new MockMultipartFile(name, "", MediaType.APPLICATION_JSON_VALUE, json(value).getBytes(StandardCharsets.UTF_8));
    }

    private MockMultipartFile imagePart(String filename) {
        return new MockMultipartFile("image", filename, MediaType.IMAGE_PNG_VALUE,
                new byte[]{1, 2, 3, 4});
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private JsonNode readJson(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    private String basic(String username, String password) {
        String encoded = Base64.getEncoder()
                .encodeToString((username + ":" + password).getBytes(StandardCharsets.UTF_8));
        return "Basic " + encoded;
    }
}
