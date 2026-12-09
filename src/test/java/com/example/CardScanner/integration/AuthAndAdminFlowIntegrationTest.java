package com.example.CardScanner.integration;

import com.example.CardScanner.card.entity.Card;
import com.example.CardScanner.card.entity.CardAccessLevel;
import com.example.CardScanner.card.entity.CardStatus;
import com.example.CardScanner.card.repository.CardRepository;
import com.example.CardScanner.user.entity.User;
import com.example.CardScanner.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class AuthAndAdminFlowIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private CardRepository cardRepository;

    @Autowired
    private UserRepository userRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        userRepository.deleteAll();
        cardRepository.deleteAll();
    }

    @Test
    void loginPageAndAuthenticationFlows_renderExpectedTemplatesAndStatuses() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(content().string(containsString("Przyłóż kartę do czytnika")));

        Card officeCard = cardRepository.save(Card.builder()
                .cardUUID(UUID.randomUUID())
                .status(CardStatus.ACTIVE)
                .accessLevel(CardAccessLevel.STANDARD_OFFICE)
                .validTo(LocalDateTime.now().plusMonths(6))
                .build());

        Card adminCard = cardRepository.save(Card.builder()
                .cardUUID(UUID.randomUUID())
                .status(CardStatus.ACTIVE)
                .accessLevel(CardAccessLevel.ADMIN)
                .validTo(LocalDateTime.now().plusMonths(6))
                .build());

        mockMvc.perform(post("/login").param("cardUUID", officeCard.getCardUUID().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("standard_office"))
                .andExpect(content().string(containsString("Witaj w naszym biurze")));

        mockMvc.perform(post("/login").param("cardUUID", adminCard.getCardUUID().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("admin"))
                .andExpect(content().string(containsString("Panel Administratora")));

        mockMvc.perform(post("/login").param("cardUUID", UUID.randomUUID().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("failed"))
                .andExpect(content().string(containsString("Mission failed sad")));

        mockMvc.perform(post("/login").param("cardUUID", "not-a-valid-uuid"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void logoutEndpoints_invalidateSessionAndRedirectToLogin() throws Exception {
        MockHttpSession postSession = new MockHttpSession();
        postSession.setAttribute("authenticated", true);

        mockMvc.perform(post("/logout").session(postSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        assertThat(postSession.isInvalid()).isTrue();

        MockHttpSession getSession = new MockHttpSession();
        getSession.setAttribute("authenticated", true);

        mockMvc.perform(get("/logout").session(getSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        assertThat(getSession.isInvalid()).isTrue();
    }

    @Test
    void adminWorkflow_createsAssignsProlongsRendersAndDeletesEntitiesInDatabase() throws Exception {
        mockMvc.perform(post("/admin/cards").param("accessLevel", "STANDARD_OFFICE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attributeExists("successMessage"));

        List<Card> cards = cardRepository.findAll();
        assertThat(cards).hasSize(1);
        Card createdCard = cards.get(0);
        assertThat(createdCard.getAccessLevel()).isEqualTo(CardAccessLevel.STANDARD_OFFICE);
        assertThat(createdCard.getStatus()).isEqualTo(CardStatus.INACTIVE);

        mockMvc.perform(post("/admin/users")
                        .param("login", "admin.test")
                        .param("password", "secret"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attributeExists("successMessage"));

        List<User> users = userRepository.findAll();
        assertThat(users).hasSize(1);
        User createdUser = users.get(0);

        mockMvc.perform(post("/admin/users/assign-card")
                        .param("userId", createdUser.getId().toString())
                        .param("cardId", createdCard.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("successMessage",
                        "Przypisano kartę ID " + createdCard.getId() + " do użytkownika ID " + createdUser.getId() + "."));

        mockMvc.perform(get("/admin"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin"))
                .andExpect(content().string(containsString("admin.test")))
                .andExpect(content().string(containsString(createdCard.getCardUUID().toString())))
                .andExpect(content().string(containsString("Card #" + createdCard.getId())));

        createdCard.setValidTo(LocalDateTime.now().minusDays(2));
        cardRepository.save(createdCard);

        mockMvc.perform(post("/admin/cards/{id}/prolong", createdCard.getId()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("successMessage",
                        "Przedłużono ważność karty ID " + createdCard.getId() + "."));

        assertThat(cardRepository.findById(createdCard.getId()).orElseThrow().getValidTo())
                .isAfter(LocalDateTime.now().plusMonths(5));

        mockMvc.perform(post("/admin/cards/{id}/status", createdCard.getId())
                        .param("status", "ACTIVE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attributeExists("errorMessage"));

        mockMvc.perform(post("/admin/users/{id}/delete", createdUser.getId()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("successMessage",
                        "Usunięto użytkownika o ID " + createdUser.getId() + "."));

        assertThat(userRepository.findById(createdUser.getId())).isEmpty();

        Card standaloneCard = cardRepository.save(Card.builder()
                .cardUUID(UUID.randomUUID())
                .status(CardStatus.INACTIVE)
                .accessLevel(CardAccessLevel.ADMIN)
                .validTo(LocalDateTime.now().plusMonths(6))
                .build());

        mockMvc.perform(post("/admin/cards/{id}/delete", standaloneCard.getId()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("successMessage",
                        "Usunięto kartę o ID " + standaloneCard.getId() + "."));

        assertThat(cardRepository.findById(standaloneCard.getId())).isEmpty();
    }
}
