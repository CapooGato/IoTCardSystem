package com.example.CardScanner.card.mapper;

import com.example.CardScanner.card.dto.CardDTO;
import com.example.CardScanner.card.entity.Card;
import com.example.CardScanner.card.entity.CardAccessLevel;
import com.example.CardScanner.card.entity.CardStatus;
import com.example.CardScanner.user.entity.User;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CardMapperTest {

    @Test
    void toDto_mapsAllFieldsIncludingUserId() {
        UUID uuid = UUID.randomUUID();
        LocalDateTime validTo = LocalDateTime.of(2027, 6, 15, 12, 30);
        User user = User.builder().id(42L).login("jan.kowalski").build();
        Card card = Card.builder()
                .id(10L)
                .cardUUID(uuid)
                .user(user)
                .status(CardStatus.ACTIVE)
                .accessLevel(CardAccessLevel.ADMIN)
                .validTo(validTo)
                .build();

        CardDTO dto = CardMapper.toDto(card);

        assertThat(dto.getId()).isEqualTo(10L);
        assertThat(dto.getCardUUID()).isEqualTo(uuid);
        assertThat(dto.getUserId()).isEqualTo(42L);
        assertThat(dto.getStatus()).isEqualTo(CardStatus.ACTIVE);
        assertThat(dto.getAccessLevel()).isEqualTo(CardAccessLevel.ADMIN);
        assertThat(dto.getValidTo()).isEqualTo(validTo);
    }

    @Test
    void toDto_setsUserIdToNullWhenUserIsNull() {
        UUID uuid = UUID.randomUUID();
        LocalDateTime validTo = LocalDateTime.of(2027, 1, 1, 0, 0);
        Card card = Card.builder()
                .id(5L)
                .cardUUID(uuid)
                .user(null)
                .status(CardStatus.INACTIVE)
                .accessLevel(CardAccessLevel.STANDARD_OFFICE)
                .validTo(validTo)
                .build();

        CardDTO dto = CardMapper.toDto(card);

        assertThat(dto.getId()).isEqualTo(5L);
        assertThat(dto.getCardUUID()).isEqualTo(uuid);
        assertThat(dto.getUserId()).isNull();
        assertThat(dto.getStatus()).isEqualTo(CardStatus.INACTIVE);
        assertThat(dto.getAccessLevel()).isEqualTo(CardAccessLevel.STANDARD_OFFICE);
        assertThat(dto.getValidTo()).isEqualTo(validTo);
    }

    @Test
    void toEntity_mapsAllCardFields() {
        UUID uuid = UUID.randomUUID();
        LocalDateTime validTo = LocalDateTime.of(2027, 3, 20, 8, 0);
        CardDTO dto = CardDTO.builder()
                .id(7L)
                .cardUUID(uuid)
                .userId(99L)
                .status(CardStatus.BLOCKED)
                .accessLevel(CardAccessLevel.STANDARD_OFFICE)
                .validTo(validTo)
                .build();

        Card entity = CardMapper.toEntity(dto);

        assertThat(entity.getId()).isEqualTo(7L);
        assertThat(entity.getCardUUID()).isEqualTo(uuid);
        assertThat(entity.getStatus()).isEqualTo(CardStatus.BLOCKED);
        assertThat(entity.getAccessLevel()).isEqualTo(CardAccessLevel.STANDARD_OFFICE);
        assertThat(entity.getValidTo()).isEqualTo(validTo);
        assertThat(entity.getUser()).isNull();
    }
}
