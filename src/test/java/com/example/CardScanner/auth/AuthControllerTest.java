package com.example.CardScanner.auth;

import com.example.CardScanner.card.service.CardService;
import com.example.CardScanner.shared.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private CardService cardService;

    @InjectMocks
    private AuthController authController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        InternalResourceViewResolver viewResolver = new InternalResourceViewResolver();
        viewResolver.setPrefix("/templates/");
        viewResolver.setSuffix(".html");

        mockMvc = MockMvcBuilders.standaloneSetup(authController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setViewResolvers(viewResolver)
                .build();
    }

    @Test
    void loginPage_returnsLoginView() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));
    }

    @Test
    void login_validStandardOfficeCard_returnsStandardOfficeView() throws Exception {
        String uuid = UUID.randomUUID().toString();
        when(cardService.verifyCardUUIDFromString(uuid)).thenReturn(true);
        when(cardService.getCardAccessLevelByCardUUID(uuid)).thenReturn("STANDARD_OFFICE");

        mockMvc.perform(post("/login").param("cardUUID", uuid))
                .andExpect(status().isOk())
                .andExpect(view().name("standard_office"));
    }

    @Test
    void login_validAdminCard_returnsAdminView() throws Exception {
        String uuid = UUID.randomUUID().toString();
        when(cardService.verifyCardUUIDFromString(uuid)).thenReturn(true);
        when(cardService.getCardAccessLevelByCardUUID(uuid)).thenReturn("ADMIN");

        mockMvc.perform(post("/login").param("cardUUID", uuid))
                .andExpect(status().isOk())
                .andExpect(view().name("admin"));
    }

    @Test
    void login_unknownCard_returnsFailedView() throws Exception {
        String uuid = UUID.randomUUID().toString();
        when(cardService.verifyCardUUIDFromString(uuid)).thenReturn(false);

        mockMvc.perform(post("/login").param("cardUUID", uuid))
                .andExpect(status().isOk())
                .andExpect(view().name("failed"));

        verify(cardService, never()).getCardAccessLevelByCardUUID(any());
    }

    @Test
    void login_invalidUuidFormat_returnsBadRequest() throws Exception {
        when(cardService.verifyCardUUIDFromString("invalid-uuid"))
                .thenThrow(new IllegalArgumentException("Invalid UUID string: invalid-uuid"));

        mockMvc.perform(post("/login").param("cardUUID", "invalid-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Invalid UUID string: invalid-uuid"));
    }
}
