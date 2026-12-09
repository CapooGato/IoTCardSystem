package com.example.CardScanner.user.mapper;

import com.example.CardScanner.card.entity.Card;
import com.example.CardScanner.user.dto.UserDTO;
import com.example.CardScanner.user.entity.User;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserMapperTest {

    @Test
    void toDto_mapsAllFieldsIncludingCardId() {
        Card card = Card.builder().id(15L).build();
        User user = User.builder()
                .id(3L)
                .login("anna.nowak")
                .password("secret123")
                .card(card)
                .build();

        UserDTO dto = UserMapper.toDto(user);

        assertThat(dto.getId()).isEqualTo(3L);
        assertThat(dto.getLogin()).isEqualTo("anna.nowak");
        assertThat(dto.getPassword()).isEqualTo("secret123");
        assertThat(dto.getCardId()).isEqualTo(15L);
    }

    @Test
    void toDto_setsCardIdToNullWhenCardIsNull() {
        User user = User.builder()
                .id(4L)
                .login("piotr.zielinski")
                .password("pass")
                .card(null)
                .build();

        UserDTO dto = UserMapper.toDto(user);

        assertThat(dto.getId()).isEqualTo(4L);
        assertThat(dto.getLogin()).isEqualTo("piotr.zielinski");
        assertThat(dto.getPassword()).isEqualTo("pass");
        assertThat(dto.getCardId()).isNull();
    }

    @Test
    void toEntity_mapsIdLoginAndPassword() {
        UserDTO dto = UserDTO.builder()
                .id(8L)
                .login("marek")
                .password("pw")
                .cardId(22L)
                .build();

        User entity = UserMapper.toEntity(dto);

        assertThat(entity.getId()).isEqualTo(8L);
        assertThat(entity.getLogin()).isEqualTo("marek");
        assertThat(entity.getPassword()).isEqualTo("pw");
        assertThat(entity.getCard()).isNull();
    }
}
