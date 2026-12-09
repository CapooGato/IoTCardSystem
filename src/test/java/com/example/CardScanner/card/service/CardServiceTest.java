package com.example.CardScanner.card.service;

import com.example.CardScanner.card.dto.CardAccessLevelRequest;
import com.example.CardScanner.card.dto.CardDTO;
import com.example.CardScanner.card.dto.CardStatusRequest;
import com.example.CardScanner.card.entity.Card;
import com.example.CardScanner.card.entity.CardAccessLevel;
import com.example.CardScanner.card.entity.CardStatus;
import com.example.CardScanner.card.repository.CardRepository;
import com.example.CardScanner.shared.ResourceNotFoundException;
import com.example.CardScanner.user.entity.User;
import com.example.CardScanner.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CardServiceTest {

    @Mock
    private CardRepository cardRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CardService cardService;

    @Test
    void saveCard_createsInactiveCardWithRandomUuidAndSixMonthsValidity() {
        CardAccessLevelRequest request = CardAccessLevelRequest.builder()
                .accessLevel(CardAccessLevel.ADMIN)
                .build();
        LocalDateTime before = LocalDateTime.now().plusMonths(6).minusMinutes(1);

        CardDTO result = cardService.saveCard(request);

        LocalDateTime after = LocalDateTime.now().plusMonths(6).plusMinutes(1);
        ArgumentCaptor<Card> cardCaptor = ArgumentCaptor.forClass(Card.class);
        verify(cardRepository).save(cardCaptor.capture());

        Card savedCard = cardCaptor.getValue();
        assertThat(savedCard.getCardUUID()).isNotNull();
        assertThat(savedCard.getStatus()).isEqualTo(CardStatus.INACTIVE);
        assertThat(savedCard.getAccessLevel()).isEqualTo(CardAccessLevel.ADMIN);
        assertThat(savedCard.getValidTo()).isBetween(before, after);

        assertThat(result.getCardUUID()).isEqualTo(savedCard.getCardUUID());
        assertThat(result.getStatus()).isEqualTo(CardStatus.INACTIVE);
        assertThat(result.getAccessLevel()).isEqualTo(CardAccessLevel.ADMIN);
        assertThat(result.getValidTo()).isEqualTo(savedCard.getValidTo());
    }

    @Test
    void getCardById_returnsCardDtoWhenCardExists() {
        UUID uuid = UUID.randomUUID();
        LocalDateTime validTo = LocalDateTime.now().plusMonths(3);
        Card card = Card.builder()
                .id(1L)
                .cardUUID(uuid)
                .status(CardStatus.ACTIVE)
                .accessLevel(CardAccessLevel.STANDARD_OFFICE)
                .validTo(validTo)
                .build();
        when(cardRepository.findById(1L)).thenReturn(Optional.of(card));

        CardDTO dto = cardService.getCardById(1L);

        assertThat(dto.getId()).isEqualTo(1L);
        assertThat(dto.getCardUUID()).isEqualTo(uuid);
        assertThat(dto.getStatus()).isEqualTo(CardStatus.ACTIVE);
        assertThat(dto.getAccessLevel()).isEqualTo(CardAccessLevel.STANDARD_OFFICE);
        assertThat(dto.getValidTo()).isEqualTo(validTo);
    }

    @Test
    void getCardById_throwsResourceNotFoundWhenMissing() {
        when(cardRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.getCardById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Card id not found.");
    }

    @Test
    void setUserToCard_setsUserAndSavesCardWhenBothExist() {
        User user = User.builder().id(5L).login("jan").build();
        Card card = Card.builder().id(10L).status(CardStatus.INACTIVE).build();
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(cardRepository.findById(10L)).thenReturn(Optional.of(card));

        cardService.setUserToCard(10L, 5L);

        assertThat(card.getUser()).isSameAs(user);
        verify(cardRepository).save(card);
    }

    @Test
    void setUserToCard_throwsWhenUserMissing() {
        when(userRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.setUserToCard(10L, 5L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("User id not found");
        verify(cardRepository, never()).save(any());
    }

    @Test
    void setUserToCard_throwsWhenCardMissing() {
        User user = User.builder().id(5L).login("jan").build();
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(cardRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.setUserToCard(10L, 5L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Card id not found.");
        verify(cardRepository, never()).save(any());
    }

    @Test
    void getCards_returnsMappedList() {
        Card first = Card.builder().id(1L).cardUUID(UUID.randomUUID()).status(CardStatus.ACTIVE).accessLevel(CardAccessLevel.ADMIN).build();
        Card second = Card.builder().id(2L).cardUUID(UUID.randomUUID()).status(CardStatus.INACTIVE).accessLevel(CardAccessLevel.STANDARD_OFFICE).build();
        when(cardRepository.findAll()).thenReturn(List.of(first, second));

        List<CardDTO> result = cardService.getCards();

        assertThat(result).hasSize(2);
        assertThat(result).extracting(CardDTO::getId).containsExactly(1L, 2L);
        assertThat(result).extracting(CardDTO::getAccessLevel)
                .containsExactly(CardAccessLevel.ADMIN, CardAccessLevel.STANDARD_OFFICE);
    }

    @Test
    void deleteCardById_delegatesToRepository() {
        cardService.deleteCardById(12L);

        verify(cardRepository).deleteById(12L);
    }

    @Test
    void updateValidToById_extendsValidToBySixMonthsAndSaves() {
        LocalDateTime oldValidTo = LocalDateTime.now().minusDays(10);
        Card card = Card.builder()
                .id(3L)
                .cardUUID(UUID.randomUUID())
                .status(CardStatus.ACTIVE)
                .accessLevel(CardAccessLevel.STANDARD_OFFICE)
                .validTo(oldValidTo)
                .build();
        when(cardRepository.findById(3L)).thenReturn(Optional.of(card));
        when(cardRepository.save(any(Card.class))).thenAnswer(inv -> inv.getArgument(0));

        LocalDateTime before = LocalDateTime.now().plusMonths(6).minusMinutes(1);
        CardDTO updated = cardService.updateValidToById(3L);
        LocalDateTime after = LocalDateTime.now().plusMonths(6).plusMinutes(1);

        assertThat(updated.getValidTo()).isBetween(before, after);
        verify(cardRepository).save(card);
    }

    @Test
    void updateValidToById_throwsWhenCardMissing() {
        when(cardRepository.findById(3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.updateValidToById(3L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Card id not found");
    }

    @Test
    void updateCardStatus_updatesStatusAndReturnsDto() {
        Card card = Card.builder()
                .id(7L)
                .cardUUID(UUID.randomUUID())
                .status(CardStatus.INACTIVE)
                .accessLevel(CardAccessLevel.STANDARD_OFFICE)
                .build();
        when(cardRepository.findById(7L)).thenReturn(Optional.of(card));
        when(cardRepository.save(any(Card.class))).thenAnswer(inv -> inv.getArgument(0));

        CardStatusRequest request = new CardStatusRequest(7L, CardStatus.ACTIVE);
        CardDTO updated = cardService.updateCardStatus(request);

        assertThat(updated.getStatus()).isEqualTo(CardStatus.ACTIVE);
        verify(cardRepository).save(card);
    }

    @Test
    void updateCardStatus_throwsWhenCardMissing() {
        when(cardRepository.findById(77L)).thenReturn(Optional.empty());

        CardStatusRequest request = new CardStatusRequest(77L, CardStatus.BLOCKED);
        assertThatThrownBy(() -> cardService.updateCardStatus(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Card not found");
    }

    @Test
    void verifyCardUUIDFromString_returnsTrueWhenPresentAndFalseWhenAbsent() {
        UUID presentUuid = UUID.randomUUID();
        UUID absentUuid = UUID.randomUUID();
        when(cardRepository.findByCardUUID(presentUuid)).thenReturn(Optional.of(new Card()));
        when(cardRepository.findByCardUUID(absentUuid)).thenReturn(Optional.empty());

        assertThat(cardService.verifyCardUUIDFromString(presentUuid.toString())).isTrue();
        assertThat(cardService.verifyCardUUIDFromString(absentUuid.toString())).isFalse();
    }

    @Test
    void verifyCardUUIDFromString_throwsIllegalArgumentExceptionForInvalidUuid() {
        assertThatThrownBy(() -> cardService.verifyCardUUIDFromString("not-a-uuid"))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(cardRepository);
    }

    @Test
    void getCardAccessLevelByCardUUID_returnsAccessLevelNameWhenFound() {
        UUID uuid = UUID.randomUUID();
        Card card = Card.builder().cardUUID(uuid).accessLevel(CardAccessLevel.ADMIN).build();
        when(cardRepository.findAccessLevelByCardUUID(uuid)).thenReturn(Optional.of(card));

        String level = cardService.getCardAccessLevelByCardUUID(uuid.toString());

        assertThat(level).isEqualTo("ADMIN");
    }

    @Test
    void getCardAccessLevelByCardUUID_throwsWhenNotFound() {
        UUID uuid = UUID.randomUUID();
        when(cardRepository.findAccessLevelByCardUUID(uuid)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.getCardAccessLevelByCardUUID(uuid.toString()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Card not found");
    }

    @Test
    void getCardAccessLevelByCardUUID_throwsIllegalArgumentExceptionForInvalidUuid() {
        assertThatThrownBy(() -> cardService.getCardAccessLevelByCardUUID("bad-uuid"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
