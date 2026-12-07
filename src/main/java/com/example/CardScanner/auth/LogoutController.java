package com.example.CardScanner.auth;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class LogoutController {

    @PostMapping("/logout")
    public String logout(HttpSession session) {
        if (session != null) session.invalidate(); // usuwa wszystkie atrybuty i kończy sesję
        return "redirect:/login";
    }

    // Opcjonalnie, gdyby ktoś wszedł w /logout przez link <a href="/logout">
    @GetMapping("/logout")
    public String logoutGet(HttpSession session) {
        return logout(session);
    }
}