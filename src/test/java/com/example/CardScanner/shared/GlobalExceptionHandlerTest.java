package com.example.CardScanner.shared;

import com.example.CardScanner.card.exception.CardAlreadyAssignedException;
import com.example.CardScanner.card.exception.CardNotActiveException;
import com.example.CardScanner.card.exception.InvalidCardUUIDException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    @Test
    void handleResourceNotFound_returnsNotFoundWithMessage() {
        ResponseEntity<String> response = handler.handleResourceNotFound(
                new ResourceNotFoundException("Resource missing"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isEqualTo("Resource missing");
    }

    @Test
    void handleCardNotActive_returnsForbiddenWithMessage() {
        ResponseEntity<String> response = handler.handleCardNotActive(
                new CardNotActiveException("Card inactive"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).isEqualTo("Card inactive");
    }

    @Test
    void handleCardAlreadyActive_returnsConflictWithMessage() {
        ResponseEntity<String> response = handler.handleCardAlreadyActive(
                new CardAlreadyAssignedException("Already assigned"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isEqualTo("Already assigned");
    }

    @Test
    void handleInvalidCardUUID_returnsUnauthorizedWithMessage() {
        ResponseEntity<String> response = handler.handleInvalidCardUUID(
                new InvalidCardUUIDException("Invalid UUID"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isEqualTo("Invalid UUID");
    }

    @Test
    void handleIllegalArgument_returnsBadRequestWithMessage() {
        ResponseEntity<String> response = handler.handleIllegalArgument(
                new IllegalArgumentException("Bad argument"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isEqualTo("Bad argument");
    }
}
