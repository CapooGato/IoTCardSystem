package com.example.CardScanner.card.repository;

import com.example.CardScanner.card.entity.Card;
import com.example.CardScanner.card.entity.CardAccessLevel;
import com.example.CardScanner.card.entity.CardStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class CardRepositoryIntegrationTest {

    @Autowired
    private CardRepository cardRepository;

    @Test
    void saveAndFindByCardUUID_persistsAndFindsCard() {
        UUID uuid = UUID.randomUUID();
        LocalDateTime validTo = LocalDateTime.now().plusMonths(6);
        Card card = Card.builder()
                .cardUUID(uuid)
                .status(CardStatus.ACTIVE)
                .accessLevel(CardAccessLevel.ADMIN)
                .validTo(validTo)
                .build();

        Card saved = cardRepository.save(card);

        assertThat(saved.getId()).isNotNull();

        Optional<Card> found = cardRepository.findByCardUUID(uuid);
        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(saved.getId());
        assertThat(found.get().getStatus()).isEqualTo(CardStatus.ACTIVE);
        assertThat(found.get().getAccessLevel()).isEqualTo(CardAccessLevel.ADMIN);
    }

    @Test
    void findByCardUUID_returnsEmptyWhenUuidDoesNotExist() {
        Optional<Card> found = cardRepository.findByCardUUID(UUID.randomUUID());

        assertThat(found).isEmpty();
    }

    @Test
    void findAccessLevelByCardUUID_returnsCardWithAccessLevel() {
        UUID uuid = UUID.randomUUID();
        Card card = Card.builder()
                .cardUUID(uuid)
                .status(CardStatus.INACTIVE)
                .accessLevel(CardAccessLevel.STANDARD_OFFICE)
                .validTo(LocalDateTime.now().plusMonths(6))
                .build();
        cardRepository.save(card);

        Optional<Card> found = cardRepository.findAccessLevelByCardUUID(uuid);

        assertThat(found).isPresent();
        assertThat(found.get().getAccessLevel()).isEqualTo(CardAccessLevel.STANDARD_OFFICE);
    }

    @Test
    void findAccessLevelByCardUUID_returnsEmptyWhenUuidDoesNotExist() {
        Optional<Card> found = cardRepository.findAccessLevelByCardUUID(UUID.randomUUID());

        assertThat(found).isEmpty();
    }
}
