package com.example.CardScanner.frontend.auth;

import com.example.CardScanner.card.service.CardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class ViewsController{

    private final CardService cardService;

    @Autowired
    public ViewsController(CardService cardService) {
        this.cardService = cardService;
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @ResponseBody
    @PostMapping("/login")
    public String loginPageForm(@RequestParam("cardUUID") String cardUUID) {
        if(cardService.verifyCardUUIDFromString(cardUUID)){
            return "success";
        }
        return "failed";
    }
}
