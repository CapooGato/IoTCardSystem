package com.example.CardScanner.card.controller;

import com.example.CardScanner.card.dto.CardAccessLevelRequest;
import com.example.CardScanner.card.dto.CardDTO;
import com.example.CardScanner.card.dto.CardStatusRequest;
import com.example.CardScanner.card.entity.CardAccessLevel;
import com.example.CardScanner.card.entity.CardStatus;
import com.example.CardScanner.card.service.CardService;
import com.example.CardScanner.shared.GlobalExceptionHandler;
import com.example.CardScanner.shared.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class CardControllerTest {

    @Mock
    private CardService cardService;

    @InjectMocks
    private CardController cardController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(cardController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        objectMapper = JsonMapper.builder().build();
    }

    @Test
    void createCard_returnsCreatedAndCardDto() throws Exception {
        UUID uuid = UUID.randomUUID();
        CardDTO responseDto = CardDTO.builder()
                .id(1L)
                .cardUUID(uuid)
                .status(CardStatus.INACTIVE)
                .accessLevel(CardAccessLevel.ADMIN)
                .validTo(LocalDateTime.of(2027, 6, 9, 12, 0))
                .build();
        when(cardService.saveCard(any(CardAccessLevelRequest.class))).thenReturn(responseDto);

        CardAccessLevelRequest request = new CardAccessLevelRequest(CardAccessLevel.ADMIN);

        mockMvc.perform(post("/api/cards/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.cardUUID").value(uuid.toString()))
                .andExpect(jsonPath("$.status").value("INACTIVE"))
                .andExpect(jsonPath("$.accessLevel").value("ADMIN"));

        ArgumentCaptor<CardAccessLevelRequest> captor = ArgumentCaptor.forClass(CardAccessLevelRequest.class);
        verify(cardService).saveCard(captor.capture());
        assertThat(captor.getValue().getAccessLevel()).isEqualTo(CardAccessLevel.ADMIN);
    }

    @Test
    void getCards_returnsOkWithCardList() throws Exception {
        CardDTO first = CardDTO.builder().id(1L).status(CardStatus.ACTIVE).accessLevel(CardAccessLevel.ADMIN).build();
        CardDTO second = CardDTO.builder().id(2L).status(CardStatus.INACTIVE).accessLevel(CardAccessLevel.STANDARD_OFFICE).build();
        when(cardService.getCards()).thenReturn(List.of(first, second));

        mockMvc.perform(get("/api/cards/"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$[1].id").value(2L))
                .andExpect(jsonPath("$[1].accessLevel").value("STANDARD_OFFICE"));
    }

    @Test
    void getCardById_returnsOkWhenFound() throws Exception {
        CardDTO dto = CardDTO.builder()
                .id(5L)
                .cardUUID(UUID.randomUUID())
                .status(CardStatus.ACTIVE)
                .accessLevel(CardAccessLevel.STANDARD_OFFICE)
                .build();
        when(cardService.getCardById(5L)).thenReturn(dto);

        mockMvc.perform(get("/api/cards/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5L))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void getCardById_returnsNotFoundWhenMissing() throws Exception {
        when(cardService.getCardById(99L)).thenThrow(new ResourceNotFoundException("Card id not found."));

        mockMvc.perform(get("/api/cards/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Card id not found."));
    }

    @Test
    void deleteCardById_returnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/cards/7"))
                .andExpect(status().isNoContent());

        verify(cardService).deleteCardById(7L);
    }

    @Test
    void prolongCard_returnsOkWithUpdatedCard() throws Exception {
        CardDTO dto = CardDTO.builder()
                .id(3L)
                .status(CardStatus.ACTIVE)
                .accessLevel(CardAccessLevel.STANDARD_OFFICE)
                .validTo(LocalDateTime.of(2027, 6, 9, 10, 0))
                .build();
        when(cardService.updateValidToById(3L)).thenReturn(dto);

        mockMvc.perform(post("/api/cards/3/prolong"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3L));

        verify(cardService).updateValidToById(3L);
    }

    @Test
    void prolongCard_returnsNotFoundWhenMissing() throws Exception {
        when(cardService.updateValidToById(33L)).thenThrow(new ResourceNotFoundException("Card id not found"));

        mockMvc.perform(post("/api/cards/33/prolong"))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Card id not found"));
    }

    @Test
    void updateCardStatus_returnsOkWithUpdatedStatus() throws Exception {
        CardDTO dto = CardDTO.builder()
                .id(4L)
                .status(CardStatus.BLOCKED)
                .accessLevel(CardAccessLevel.STANDARD_OFFICE)
                .build();
        when(cardService.updateCardStatus(any(CardStatusRequest.class))).thenReturn(dto);

        CardStatusRequest request = new CardStatusRequest(4L, CardStatus.BLOCKED);

        mockMvc.perform(post("/api/cards/4/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(4L))
                .andExpect(jsonPath("$.status").value("BLOCKED"));

        ArgumentCaptor<CardStatusRequest> captor = ArgumentCaptor.forClass(CardStatusRequest.class);
        verify(cardService).updateCardStatus(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(4L);
        assertThat(captor.getValue().getStatus()).isEqualTo(CardStatus.BLOCKED);
    }
}
