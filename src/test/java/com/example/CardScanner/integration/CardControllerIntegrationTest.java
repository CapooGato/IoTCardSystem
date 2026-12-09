package com.example.CardScanner.integration;

import com.example.CardScanner.card.dto.CardAccessLevelRequest;
import com.example.CardScanner.card.dto.CardDTO;
import com.example.CardScanner.card.dto.CardStatusRequest;
import com.example.CardScanner.card.entity.Card;
import com.example.CardScanner.card.entity.CardAccessLevel;
import com.example.CardScanner.card.entity.CardStatus;
import com.example.CardScanner.card.repository.CardRepository;
import com.example.CardScanner.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class CardControllerIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private CardRepository cardRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        userRepository.deleteAll();
        cardRepository.deleteAll();
    }

    @Test
    void fullCardLifecycle_createGetProlongStatusDelete() throws Exception {
        CardAccessLevelRequest createReq = CardAccessLevelRequest.builder()
                .accessLevel(CardAccessLevel.ADMIN)
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/cards/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.cardUUID").isNotEmpty())
                .andExpect(jsonPath("$.status").value("INACTIVE"))
                .andExpect(jsonPath("$.accessLevel").value("ADMIN"))
                .andReturn();

        CardDTO created = objectMapper.readValue(createResult.getResponse().getContentAsString(), CardDTO.class);
        Long cardId = created.getId();

        assertThat(cardRepository.findById(cardId)).isPresent();

        mockMvc.perform(get("/api/cards/"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(cardId));

        mockMvc.perform(get("/api/cards/{id}", cardId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cardUUID").value(created.getCardUUID().toString()));

        CardStatusRequest statusReq = new CardStatusRequest(cardId, CardStatus.ACTIVE);
        mockMvc.perform(post("/api/cards/{id}/status", cardId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        assertThat(cardRepository.findById(cardId).orElseThrow().getStatus()).isEqualTo(CardStatus.ACTIVE);

        Card persisted = cardRepository.findById(cardId).orElseThrow();
        persisted.setValidTo(LocalDateTime.now().minusDays(5));
        cardRepository.save(persisted);

        mockMvc.perform(post("/api/cards/{id}/prolong", cardId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(cardId));

        LocalDateTime prolongedValidTo = cardRepository.findById(cardId).orElseThrow().getValidTo();
        assertThat(prolongedValidTo).isAfter(LocalDateTime.now().plusMonths(5));

        mockMvc.perform(delete("/api/cards/{id}", cardId))
                .andExpect(status().isNoContent());

        assertThat(cardRepository.findById(cardId)).isEmpty();

        mockMvc.perform(get("/api/cards/{id}", cardId))
                .andExpect(status().isNotFound());
    }

    @Test
    void operationsOnMissingCard_returnNotFound() throws Exception {
        mockMvc.perform(get("/api/cards/99999"))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Card id not found."));

        mockMvc.perform(post("/api/cards/99999/prolong"))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Card id not found"));

        CardStatusRequest statusReq = new CardStatusRequest(99999L, CardStatus.BLOCKED);
        mockMvc.perform(post("/api/cards/99999/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusReq)))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Card not found"));
    }

    @Test
    void getCards_returnsMultiplePersistedCards() throws Exception {
        cardRepository.save(Card.builder()
                .cardUUID(UUID.randomUUID())
                .status(CardStatus.INACTIVE)
                .accessLevel(CardAccessLevel.STANDARD_OFFICE)
                .validTo(LocalDateTime.now().plusMonths(6))
                .build());
        cardRepository.save(Card.builder()
                .cardUUID(UUID.randomUUID())
                .status(CardStatus.BLOCKED)
                .accessLevel(CardAccessLevel.ADMIN)
                .validTo(LocalDateTime.now().plusMonths(6))
                .build());

        mockMvc.perform(get("/api/cards/"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }
}
