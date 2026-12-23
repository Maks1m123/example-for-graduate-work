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

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
class ImageControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldStoreReturnAndDeleteAdAndUserImages() throws Exception {
        register("image_owner@example.com", "password123", "Owner", "Petrov", "USER")
                .andExpect(status().isCreated());
        register("image_commenter@example.com", "password123", "Commenter", "Ivanov", "USER")
                .andExpect(status().isCreated());

        String ownerAuth = basic("image_owner@example.com", "password123");
        String commenterAuth = basic("image_commenter@example.com", "password123");

        byte[] firstImage = new byte[]{10, 20, 30, 40};
        MvcResult addAdResult = mockMvc.perform(multipart("/ads")
                        .file(jsonPart("properties", Map.of(
                                "title", "Ad with picture",
                                "price", 12000,
                                "description", "Ad description with photo")))
                        .file(new MockMultipartFile("image", "first.png", MediaType.IMAGE_PNG_VALUE, firstImage))
                        .header(HttpHeaders.AUTHORIZATION, ownerAuth))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.image").value(org.hamcrest.Matchers.startsWith("/images/")))
                .andReturn();

        JsonNode createdAd = readJson(addAdResult);
        int adId = createdAd.get("pk").asInt();
        String firstImageUrl = createdAd.get("image").asText();

        mockMvc.perform(get(firstImageUrl))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(firstImage));

        byte[] secondImage = new byte[]{5, 6, 7, 8, 9};
        MvcResult updateImageResult = mockMvc.perform(multipart("/ads/{id}/image", adId)
                        .file(new MockMultipartFile("image", "second.jpg", MediaType.IMAGE_JPEG_VALUE, secondImage))
                        .with(request -> {
                            request.setMethod("PATCH");
                            return request;
                        })
                        .header(HttpHeaders.AUTHORIZATION, ownerAuth))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_OCTET_STREAM))
                .andReturn();
        assertArrayEquals(secondImage, updateImageResult.getResponse().getContentAsByteArray());

        MvcResult adAfterUpdate = mockMvc.perform(get("/ads/{id}", adId))
                .andExpect(status().isOk())
                .andReturn();
        String secondImageUrl = readJson(adAfterUpdate).get("image").asText();
        assertTrue(secondImageUrl.startsWith("/images/"));
        assertTrue(!firstImageUrl.equals(secondImageUrl));

        mockMvc.perform(get(secondImageUrl))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes(secondImage));

        mockMvc.perform(get(firstImageUrl))
                .andExpect(status().isNotFound());

        byte[] commenterAvatar = new byte[]{21, 22, 23};
        mockMvc.perform(multipart("/users/me/image")
                        .file(new MockMultipartFile("image", "avatar.png", MediaType.IMAGE_PNG_VALUE, commenterAvatar))
                        .with(request -> {
                            request.setMethod("PATCH");
                            return request;
                        })
                        .header(HttpHeaders.AUTHORIZATION, commenterAuth))
                .andExpect(status().isOk());

        MvcResult profile = mockMvc.perform(get("/users/me")
                        .header(HttpHeaders.AUTHORIZATION, commenterAuth))
                .andExpect(status().isOk())
                .andReturn();
        String commenterAvatarUrl = readJson(profile).get("image").asText();
        assertTrue(commenterAvatarUrl.startsWith("/images/"));

        mockMvc.perform(get(commenterAvatarUrl))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(commenterAvatar));

        MvcResult addCommentResult = mockMvc.perform(post("/ads/{id}/comments", adId)
                        .header(HttpHeaders.AUTHORIZATION, commenterAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("text", "Comment with avatar"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authorImage").value(commenterAvatarUrl))
                .andReturn();
        assertTrue(readJson(addCommentResult).get("pk").asInt() > 0);

        mockMvc.perform(get("/ads/{id}/comments", adId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].authorImage").value(commenterAvatarUrl));

        mockMvc.perform(get("/ads"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].image").value(secondImageUrl));

        mockMvc.perform(get("/images/does-not-exist.png"))
                .andExpect(status().isNotFound());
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
        return new MockMultipartFile(name, "", MediaType.APPLICATION_JSON_VALUE,
                json(value).getBytes(StandardCharsets.UTF_8));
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
