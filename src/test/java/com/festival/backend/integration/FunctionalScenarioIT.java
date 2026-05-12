package com.festival.backend.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.festival.backend.application.service.RegistrationVerificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Сценарии для раздела 4.4.1 (функциональное тестирование): цепочки «как у пользователя» через HTTP API.
 * Для отчёта можно приложить скриншоты прогона в IDE или логов, плюс скриншоты UI по таблице в docs/4.4.1-functional-testing.md
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class FunctionalScenarioIT {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:15-alpine");

    @DynamicPropertySource
    static void datasourceProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RegistrationVerificationService registrationVerificationService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void participantProfileAfterRegistration() throws Exception {
        String email = "ft-participant-" + System.nanoTime() + "@example.com";
        registerParticipant(email);

        String access = login(email, "Password123!");

        mockMvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer " + access))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.roles", hasItem("PARTICIPANT")));
    }

    @Test
    void participantCannotSubmitApplicationForMissingFestival() throws Exception {
        String email = "ft-app-" + System.nanoTime() + "@example.com";
        registerParticipant(email);
        String access = login(email, "Password123!");

        String body = "{\"message\":\"Тестовая заявка\"}";
        mockMvc.perform(
                        post("/api/v1/festivals/999999999/applications")
                                .header("Authorization", "Bearer " + access)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                .andExpect(status().isNotFound());
    }

    private void registerParticipant(String email) throws Exception {
        mockMvc.perform(
                        post("/api/v1/auth/register/send-code")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"email\": \"" + email + "\"}"))
                .andExpect(status().isNoContent());
        String code = registrationVerificationService.peekStoredCodeForTests(email);
        String registerJson =
                """
                {
                  "email": "%s",
                  "password": "Password123!",
                  "firstName": "FN",
                  "lastName": "LN",
                  "verificationCode": "%s"
                }
                """
                        .formatted(email, code);
        mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(registerJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isString());
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"email\": \"" + email + "\", \"password\": \"" + password + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isString())
                .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.get("accessToken").asText();
    }
}
