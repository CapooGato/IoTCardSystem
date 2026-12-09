package com.example.CardScanner.user.service;

import com.example.CardScanner.card.entity.Card;
import com.example.CardScanner.card.entity.CardStatus;
import com.example.CardScanner.card.exception.CardAlreadyAssignedException;
import com.example.CardScanner.card.repository.CardRepository;
import com.example.CardScanner.shared.ResourceNotFoundException;
import com.example.CardScanner.user.dto.UserCreateRequest;
import com.example.CardScanner.user.dto.UserDTO;
import com.example.CardScanner.user.entity.User;
import com.example.CardScanner.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private CardRepository cardRepository;

    @InjectMocks
    private UserService userService;

    @Test
    void saveUser_persistsAndReturnsUserDto() {
        UserCreateRequest request = UserCreateRequest.builder()
                .login("jan.kowalski")
                .password("secret")
                .build();
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        UserDTO result = userService.saveUser(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getLogin()).isEqualTo("jan.kowalski");
        assertThat(captor.getValue().getPassword()).isEqualTo("secret");

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getLogin()).isEqualTo("jan.kowalski");
        assertThat(result.getPassword()).isEqualTo("secret");
        assertThat(result.getCardId()).isNull();
    }

    @Test
    void addCardForUser_assignsInactiveCardAndSavesUser() {
        User user = User.builder().id(1L).login("jan").password("pw").card(null).build();
        Card card = Card.builder().id(10L).status(CardStatus.INACTIVE).build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(cardRepository.findById(10L)).thenReturn(Optional.of(card));
        when(userRepository.save(user)).thenReturn(user);

        UserDTO result = userService.addCardForUser(1L, 10L);

        assertThat(user.getCard()).isSameAs(card);
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getLogin()).isEqualTo("jan");
        assertThat(result.getPassword()).isEqualTo("pw");
        assertThat(result.getCardId()).isEqualTo(10L);
        verify(userRepository).save(user);
    }

    @Test
    void addCardForUser_throwsWhenUserNotFound() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.addCardForUser(1L, 10L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("User id not found.");
        verifyNoInteractions(cardRepository);
    }

    @Test
    void addCardForUser_throwsWhenUserAlreadyHasCard() {
        Card existing = Card.builder().id(5L).status(CardStatus.INACTIVE).build();
        User user = User.builder().id(1L).login("jan").card(existing).build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> userService.addCardForUser(1L, 10L))
                .isInstanceOf(CardAlreadyAssignedException.class)
                .hasMessage("User already has a card.");
        verifyNoInteractions(cardRepository);
        verify(userRepository, never()).save(any());
    }

    @Test
    void addCardForUser_throwsWhenCardNotFound() {
        User user = User.builder().id(1L).login("jan").card(null).build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(cardRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.addCardForUser(1L, 10L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Card id not found.");
        verify(userRepository, never()).save(any());
    }

    @Test
    void addCardForUser_throwsWhenCardIsAlreadyActive() {
        User user = User.builder().id(1L).login("jan").card(null).build();
        Card activeCard = Card.builder().id(10L).status(CardStatus.ACTIVE).build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(cardRepository.findById(10L)).thenReturn(Optional.of(activeCard));

        assertThatThrownBy(() -> userService.addCardForUser(1L, 10L))
                .isInstanceOf(CardAlreadyAssignedException.class)
                .hasMessage("Card already active and in use.");
        verify(userRepository, never()).save(any());
    }

    @Test
    void getUserById_returnsUserDtoWhenFound() {
        Card card = Card.builder().id(8L).build();
        User user = User.builder().id(2L).login("anna").password("123").card(card).build();
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));

        UserDTO result = userService.getUserById(2L);

        assertThat(result.getId()).isEqualTo(2L);
        assertThat(result.getLogin()).isEqualTo("anna");
        assertThat(result.getCardId()).isEqualTo(8L);
    }

    @Test
    void getUserById_throwsWhenNotFound() {
        when(userRepository.findById(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUserById(2L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("User id not found");
    }

    @Test
    void getUsers_returnsMappedList() {
        User u1 = User.builder().id(1L).login("u1").password("p1").build();
        User u2 = User.builder().id(2L).login("u2").password("p2").card(Card.builder().id(9L).build()).build();
        when(userRepository.findAll()).thenReturn(List.of(u1, u2));

        List<UserDTO> users = userService.getUsers();

        assertThat(users).hasSize(2);
        assertThat(users).extracting(UserDTO::getLogin).containsExactly("u1", "u2");
        assertThat(users).extracting(UserDTO::getCardId).containsExactly(null, 9L);
    }

    @Test
    void deleteUserById_delegatesToRepository() {
        userService.deleteUserById(4L);

        verify(userRepository).deleteById(4L);
    }
}
