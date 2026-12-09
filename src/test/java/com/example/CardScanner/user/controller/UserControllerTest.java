package com.example.CardScanner.user.controller;

import com.example.CardScanner.card.exception.CardAlreadyAssignedException;
import com.example.CardScanner.shared.GlobalExceptionHandler;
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
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;

    @InjectMocks
    private UserController userController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(userController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        objectMapper = JsonMapper.builder().build();
    }

    @Test
    void createUser_returnsCreatedAndUserDto() throws Exception {
        UserDTO dto = UserDTO.builder()
                .id(1L)
                .login("jan.kowalski")
                .password("secret")
                .build();
        when(userService.saveUser(any(UserCreateRequest.class))).thenReturn(dto);

        UserCreateRequest request = new UserCreateRequest("jan.kowalski", "secret");

        mockMvc.perform(post("/api/users/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.login").value("jan.kowalski"));

        ArgumentCaptor<UserCreateRequest> captor = ArgumentCaptor.forClass(UserCreateRequest.class);
        verify(userService).saveUser(captor.capture());
        assertThat(captor.getValue().getLogin()).isEqualTo("jan.kowalski");
        assertThat(captor.getValue().getPassword()).isEqualTo("secret");
    }

    @Test
    void addCardToUser_returnsOkWithUpdatedUserDto() throws Exception {
        UserDTO dto = UserDTO.builder()
                .id(2L)
                .login("anna")
                .password("pw")
                .cardId(10L)
                .build();
        when(userService.addCardForUser(2L, 10L)).thenReturn(dto);

        mockMvc.perform(post("/api/users/2/card/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2L))
                .andExpect(jsonPath("$.cardId").value(10L));
    }

    @Test
    void addCardToUser_returnsConflictWhenAlreadyAssigned() throws Exception {
        when(userService.addCardForUser(2L, 10L))
                .thenThrow(new CardAlreadyAssignedException("User already has a card."));

        mockMvc.perform(post("/api/users/2/card/10"))
                .andExpect(status().isConflict())
                .andExpect(content().string("User already has a card."));
    }

    @Test
    void addCardToUser_returnsNotFoundWhenUserOrCardMissing() throws Exception {
        when(userService.addCardForUser(99L, 10L))
                .thenThrow(new ResourceNotFoundException("User id not found."));

        mockMvc.perform(post("/api/users/99/card/10"))
                .andExpect(status().isNotFound())
                .andExpect(content().string("User id not found."));
    }

    @Test
    void getUsers_returnsOkWithList() throws Exception {
        UserDTO u1 = UserDTO.builder().id(1L).login("u1").build();
        UserDTO u2 = UserDTO.builder().id(2L).login("u2").cardId(5L).build();
        when(userService.getUsers()).thenReturn(List.of(u1, u2));

        mockMvc.perform(get("/api/users/"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].login").value("u1"))
                .andExpect(jsonPath("$[1].cardId").value(5L));
    }

    @Test
    void getUserById_returnsOkWhenFound() throws Exception {
        UserDTO dto = UserDTO.builder().id(3L).login("marek").cardId(8L).build();
        when(userService.getUserById(3L)).thenReturn(dto);

        mockMvc.perform(get("/api/users/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3L))
                .andExpect(jsonPath("$.login").value("marek"))
                .andExpect(jsonPath("$.cardId").value(8L));
    }

    @Test
    void getUserById_returnsNotFoundWhenMissing() throws Exception {
        when(userService.getUserById(404L)).thenThrow(new ResourceNotFoundException("User id not found"));

        mockMvc.perform(get("/api/users/404"))
                .andExpect(status().isNotFound())
                .andExpect(content().string("User id not found"));
    }

    @Test
    void deleteUserById_returnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/users/6"))
                .andExpect(status().isNoContent());

        verify(userService).deleteUserById(6L);
    }
}
