package com.example.CardScanner.user.repository;

import com.example.CardScanner.card.entity.Card;
import com.example.CardScanner.card.entity.CardAccessLevel;
import com.example.CardScanner.card.entity.CardStatus;
import com.example.CardScanner.card.repository.CardRepository;
import com.example.CardScanner.user.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class UserRepositoryIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CardRepository cardRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void saveAndFindByLogin_persistsAndFindsUser() {
        User user = User.builder()
                .login("jan.kowalski")
                .password("haslo123")
                .build();

        User saved = userRepository.save(user);
        entityManager.flush();
        entityManager.clear();

        User found = userRepository.findByLogin("jan.kowalski");
        assertThat(found).isNotNull();
        assertThat(found.getId()).isEqualTo(saved.getId());
        assertThat(found.getPassword()).isEqualTo("haslo123");
    }

    @Test
    void findByLogin_returnsNullWhenNotFound() {
        User found = userRepository.findByLogin("nonexistent.user");

        assertThat(found).isNull();
    }

    @Test
    void saveUserWithCard_persistsOneToOneAssociation() {
        Card card = cardRepository.save(Card.builder()
                .cardUUID(UUID.randomUUID())
                .status(CardStatus.INACTIVE)
                .accessLevel(CardAccessLevel.STANDARD_OFFICE)
                .validTo(LocalDateTime.now().plusMonths(6))
                .build());

        User user = userRepository.save(User.builder()
                .login("anna.nowak")
                .password("secret")
                .card(card)
                .build());

        entityManager.flush();
        entityManager.clear();

        User reloaded = userRepository.findById(user.getId()).orElseThrow();
        assertThat(reloaded.getCard()).isNotNull();
        assertThat(reloaded.getCard().getId()).isEqualTo(card.getId());
        assertThat(reloaded.getCard().getCardUUID()).isEqualTo(card.getCardUUID());
    }
}
