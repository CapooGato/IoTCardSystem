package com.example.CardScanner.auth;

import com.example.CardScanner.card.dto.CardAccessLevelRequest;
import com.example.CardScanner.card.dto.CardDTO;
import com.example.CardScanner.card.dto.CardStatusRequest;
import com.example.CardScanner.card.entity.CardAccessLevel;
import com.example.CardScanner.card.entity.CardStatus;
import com.example.CardScanner.card.exception.CardAlreadyAssignedException;
import com.example.CardScanner.card.service.CardService;
import com.example.CardScanner.shared.ResourceNotFoundException;
import com.example.CardScanner.user.dto.UserCreateRequest;
import com.example.CardScanner.user.dto.UserDTO;
import com.example.CardScanner.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AdminPageControllerTest {

    @Mock
    private UserService userService;

    @Mock
    private CardService cardService;

    @InjectMocks
    private AdminPageController adminPageController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        InternalResourceViewResolver viewResolver = new InternalResourceViewResolver();
        viewResolver.setPrefix("/templates/");
        viewResolver.setSuffix(".html");

        mockMvc = MockMvcBuilders.standaloneSetup(adminPageController)
                .setViewResolvers(viewResolver)
                .build();
    }

    @Test
    void adminPage_populatesModelAndReturnsAdminView() throws Exception {
        List<UserDTO> users = List.of(UserDTO.builder().id(1L).login("jan").build());
        List<CardDTO> cards = List.of(CardDTO.builder().id(10L).status(CardStatus.INACTIVE).build());
        when(userService.getUsers()).thenReturn(users);
        when(cardService.getCards()).thenReturn(cards);

        mockMvc.perform(get("/admin"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin"))
                .andExpect(model().attribute("users", users))
                .andExpect(model().attribute("cards", cards));
    }

    @Test
    void createCard_redirectsWithSuccessMessage() throws Exception {
        when(cardService.saveCard(any(CardAccessLevelRequest.class)))
                .thenReturn(CardDTO.builder().id(5L).accessLevel(CardAccessLevel.ADMIN).build());

        mockMvc.perform(post("/admin/cards").param("accessLevel", "ADMIN"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("successMessage", "Dodano kartę ID 5."));

        ArgumentCaptor<CardAccessLevelRequest> captor = ArgumentCaptor.forClass(CardAccessLevelRequest.class);
        verify(cardService).saveCard(captor.capture());
        assertThat(captor.getValue().getAccessLevel()).isEqualTo(CardAccessLevel.ADMIN);
    }

    @Test
    void createCard_redirectsWithErrorMessageOnException() throws Exception {
        when(cardService.saveCard(any(CardAccessLevelRequest.class)))
                .thenThrow(new RuntimeException("DB error"));

        mockMvc.perform(post("/admin/cards").param("accessLevel", "STANDARD_OFFICE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("errorMessage", "DB error"));
    }

    @Test
    void prolongCard_redirectsWithSuccessMessage() throws Exception {
        when(cardService.updateValidToById(3L)).thenReturn(CardDTO.builder().id(3L).build());

        mockMvc.perform(post("/admin/cards/3/prolong"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("successMessage", "Przedłużono ważność karty ID 3."));
    }

    @Test
    void prolongCard_redirectsWithErrorMessageWhenNotFound() throws Exception {
        when(cardService.updateValidToById(3L))
                .thenThrow(new ResourceNotFoundException("Card id not found"));

        mockMvc.perform(post("/admin/cards/3/prolong"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("errorMessage", "Card id not found"));
    }

    @Test
    void updateCardStatus_passesStatusRequestAndRedirectsWithSuccessWhenServiceSucceeds() throws Exception {
        when(cardService.updateCardStatus(any(CardStatusRequest.class)))
                .thenReturn(CardDTO.builder().id(4L).status(CardStatus.ACTIVE).build());

        mockMvc.perform(post("/admin/cards/4/status").param("status", "ACTIVE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("successMessage", "Zmieniono status karty ID 4 na ACTIVE."));

        ArgumentCaptor<CardStatusRequest> captor = ArgumentCaptor.forClass(CardStatusRequest.class);
        verify(cardService).updateCardStatus(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(CardStatus.ACTIVE);
    }

    @Test
    void updateCardStatus_redirectsWithErrorMessageWhenServiceThrows() throws Exception {
        when(cardService.updateCardStatus(any(CardStatusRequest.class)))
                .thenThrow(new ResourceNotFoundException("Card not found"));

        mockMvc.perform(post("/admin/cards/4/status").param("status", "ACTIVE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("errorMessage", "Card not found"));
    }

    @Test
    void deleteCard_redirectsWithSuccessMessage() throws Exception {
        mockMvc.perform(post("/admin/cards/9/delete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("successMessage", "Usunięto kartę o ID 9."));

        verify(cardService).deleteCardById(9L);
    }

    @Test
    void createUser_redirectsWithSuccessMessage() throws Exception {
        when(userService.saveUser(any(UserCreateRequest.class)))
                .thenReturn(UserDTO.builder().id(11L).login("jan.kowalski").build());

        mockMvc.perform(post("/admin/users")
                        .param("login", "jan.kowalski")
                        .param("password", "secret"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("successMessage", "Utworzono użytkownika jan.kowalski (ID: 11)."));
    }

    @Test
    void assignCard_redirectsWithSuccessMessage() throws Exception {
        when(userService.addCardForUser(1L, 2L))
                .thenReturn(UserDTO.builder().id(1L).cardId(2L).build());

        mockMvc.perform(post("/admin/users/assign-card")
                        .param("userId", "1")
                        .param("cardId", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("successMessage", "Przypisano kartę ID 2 do użytkownika ID 1."));
    }

    @Test
    void assignCard_redirectsWithErrorMessageWhenAlreadyAssigned() throws Exception {
        when(userService.addCardForUser(1L, 2L))
                .thenThrow(new CardAlreadyAssignedException("User already has a card."));

        mockMvc.perform(post("/admin/users/assign-card")
                        .param("userId", "1")
                        .param("cardId", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("errorMessage", "User already has a card."));
    }

    @Test
    void deleteUser_redirectsWithSuccessMessage() throws Exception {
        mockMvc.perform(post("/admin/users/7/delete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("successMessage", "Usunięto użytkownika o ID 7."));

        verify(userService).deleteUserById(7L);
    }
}
