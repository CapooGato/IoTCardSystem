package com.example.CardScanner.integration;

import com.example.CardScanner.card.dto.CardAccessLevelRequest;
import com.example.CardScanner.card.dto.CardDTO;
import com.example.CardScanner.card.dto.CardStatusRequest;
import com.example.CardScanner.card.entity.CardAccessLevel;
import com.example.CardScanner.card.entity.CardStatus;
import com.example.CardScanner.card.repository.CardRepository;
import com.example.CardScanner.user.dto.UserCreateRequest;
import com.example.CardScanner.user.dto.UserDTO;
import com.example.CardScanner.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CardScannerHttpEndToEndIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CardRepository cardRepository;

    private HttpClient httpClient;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        cardRepository.deleteAll();
        httpClient = HttpClient.newHttpClient();
    }

    @Test
    void fullEndToEndUserJourney_overRealEmbeddedHttpServer() throws Exception {
        String baseUrl = "http://localhost:" + port;

        // 1. Create a STANDARD_OFFICE card via REST API
        String cardPayload = objectMapper.writeValueAsString(
                CardAccessLevelRequest.builder().accessLevel(CardAccessLevel.STANDARD_OFFICE).build());
        HttpResponse<String> cardResponse = httpClient.send(
                HttpRequest.newBuilder()
                        .uri(URI.create(baseUrl + "/api/cards/"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(cardPayload))
                        .build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(cardResponse.statusCode()).isEqualTo(201);
        CardDTO createdCard = objectMapper.readValue(cardResponse.body(), CardDTO.class);

        // 2. Create a user via REST API
        String userPayload = objectMapper.writeValueAsString(new UserCreateRequest("e2e.user", "pass123"));
        HttpResponse<String> userResponse = httpClient.send(
                HttpRequest.newBuilder()
                        .uri(URI.create(baseUrl + "/api/users/"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(userPayload))
                        .build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(userResponse.statusCode()).isEqualTo(201);
        UserDTO createdUser = objectMapper.readValue(userResponse.body(), UserDTO.class);

        // 3. Assign card to user
        HttpResponse<String> assignResponse = httpClient.send(
                HttpRequest.newBuilder()
                        .uri(URI.create(baseUrl + "/api/users/" + createdUser.getId() + "/card/" + createdCard.getId()))
                        .POST(HttpRequest.BodyPublishers.noBody())
                        .build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(assignResponse.statusCode()).isEqualTo(200);
        UserDTO assignedUser = objectMapper.readValue(assignResponse.body(), UserDTO.class);
        assertThat(assignedUser.getCardId()).isEqualTo(createdCard.getId());

        // 4. Activate the card
        String statusPayload = objectMapper.writeValueAsString(
                new CardStatusRequest(createdCard.getId(), CardStatus.ACTIVE));
        HttpResponse<String> statusResponse = httpClient.send(
                HttpRequest.newBuilder()
                        .uri(URI.create(baseUrl + "/api/cards/" + createdCard.getId() + "/status"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(statusPayload))
                        .build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(statusResponse.statusCode()).isEqualTo(200);
        CardDTO activatedCard = objectMapper.readValue(statusResponse.body(), CardDTO.class);
        assertThat(activatedCard.getStatus()).isEqualTo(CardStatus.ACTIVE);

        // 5. Authenticate at /login using cardUUID form submission
        String formBody = "cardUUID=" + URLEncoder.encode(createdCard.getCardUUID().toString(), StandardCharsets.UTF_8);
        HttpResponse<String> loginResponse = httpClient.send(
                HttpRequest.newBuilder()
                        .uri(URI.create(baseUrl + "/login"))
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(formBody))
                        .build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(loginResponse.statusCode()).isEqualTo(200);
        assertThat(loginResponse.body()).contains("Witaj w naszym biurze");
    }
}
