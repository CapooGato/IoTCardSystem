package com.example.CardScanner.card.repository;

import com.example.CardScanner.card.entity.Card;
import com.example.CardScanner.card.entity.CardAccessLevel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CardRepository extends JpaRepository<Card, Long> {
    Optional<Card> findByCardUUID(UUID cardUUID);
    Optional<Card> findAccessLevelByCardUUID(UUID cardUUID);
}
