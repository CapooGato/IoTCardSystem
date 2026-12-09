package com.example.CardScanner.integration;

import com.example.CardScanner.card.entity.Card;
import com.example.CardScanner.card.entity.CardAccessLevel;
import com.example.CardScanner.card.entity.CardStatus;
import com.example.CardScanner.card.repository.CardRepository;
import com.example.CardScanner.user.dto.UserCreateRequest;
import com.example.CardScanner.user.dto.UserDTO;
import com.example.CardScanner.user.entity.User;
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
class UserControllerIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CardRepository cardRepository;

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
    void fullUserLifecycle_createAssignCardGetDelete() throws Exception {
        UserCreateRequest createReq = new UserCreateRequest("jan.kowalski", "secret123");

        MvcResult createResult = mockMvc.perform(post("/api/users/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.login").value("jan.kowalski"))
                .andExpect(jsonPath("$.cardId").doesNotExist())
                .andReturn();

        UserDTO createdUser = objectMapper.readValue(createResult.getResponse().getContentAsString(), UserDTO.class);
        Long userId = createdUser.getId();

        Card inactiveCard = cardRepository.save(Card.builder()
                .cardUUID(UUID.randomUUID())
                .status(CardStatus.INACTIVE)
                .accessLevel(CardAccessLevel.STANDARD_OFFICE)
                .validTo(LocalDateTime.now().plusMonths(6))
                .build());

        mockMvc.perform(post("/api/users/{id}/card/{cardId}", userId, inactiveCard.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId))
                .andExpect(jsonPath("$.cardId").value(inactiveCard.getId()));

        mockMvc.perform(get("/api/users/{id}", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value("jan.kowalski"))
                .andExpect(jsonPath("$.cardId").value(inactiveCard.getId()));

        mockMvc.perform(get("/api/users/"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].cardId").value(inactiveCard.getId()));

        mockMvc.perform(delete("/api/users/{id}", userId))
                .andExpect(status().isNoContent());

        assertThat(userRepository.findById(userId)).isEmpty();
        mockMvc.perform(get("/api/users/{id}", userId))
                .andExpect(status().isNotFound());
    }

    @Test
    void assignCard_returnsConflictWhenUserAlreadyHasCard() throws Exception {
        Card firstCard = cardRepository.save(Card.builder()
                .cardUUID(UUID.randomUUID())
                .status(CardStatus.INACTIVE)
                .accessLevel(CardAccessLevel.STANDARD_OFFICE)
                .validTo(LocalDateTime.now().plusMonths(6))
                .build());
        Card secondCard = cardRepository.save(Card.builder()
                .cardUUID(UUID.randomUUID())
                .status(CardStatus.INACTIVE)
                .accessLevel(CardAccessLevel.ADMIN)
                .validTo(LocalDateTime.now().plusMonths(6))
                .build());
        User user = userRepository.save(User.builder()
                .login("anna")
                .password("pw")
                .build());

        mockMvc.perform(post("/api/users/{id}/card/{cardId}", user.getId(), firstCard.getId()))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/users/{id}/card/{cardId}", user.getId(), secondCard.getId()))
                .andExpect(status().isConflict())
                .andExpect(content().string("User already has a card."));
    }

    @Test
    void assignCard_returnsConflictWhenCardIsActive() throws Exception {
        Card activeCard = cardRepository.save(Card.builder()
                .cardUUID(UUID.randomUUID())
                .status(CardStatus.ACTIVE)
                .accessLevel(CardAccessLevel.STANDARD_OFFICE)
                .validTo(LocalDateTime.now().plusMonths(6))
                .build());
        User user = userRepository.save(User.builder()
                .login("marek")
                .password("pw")
                .build());

        mockMvc.perform(post("/api/users/{id}/card/{cardId}", user.getId(), activeCard.getId()))
                .andExpect(status().isConflict())
                .andExpect(content().string("Card already active and in use."));
    }

    @Test
    void assignCard_returnsNotFoundWhenUserOrCardDoesNotExist() throws Exception {
        User user = userRepository.save(User.builder().login("piotr").password("pw").build());

        mockMvc.perform(post("/api/users/{id}/card/{cardId}", 99999L, 1L))
                .andExpect(status().isNotFound())
                .andExpect(content().string("User id not found."));

        mockMvc.perform(post("/api/users/{id}/card/{cardId}", user.getId(), 99999L))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Card id not found."));
    }
}
