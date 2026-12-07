package com.example.CardScanner.auth;

import com.example.CardScanner.card.service.CardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    private final CardService cardService;

    @Autowired
    public AuthController(CardService cardService) {
        this.cardService = cardService;
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }
    @PostMapping("/login")
    public String login(@RequestParam("cardUUID") String cardUUID){
        boolean isValid = cardService.verifyCardUUIDFromString(cardUUID);
        if(isValid){
            return cardService.getCardAccessLevelByCardUUID(cardUUID).toLowerCase();
        }
        return "failed";
    }
}
