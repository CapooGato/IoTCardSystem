package com.example.CardScanner.auth;

import com.example.CardScanner.card.dto.CardAccessLevelRequest;
import com.example.CardScanner.card.dto.CardDTO;
import com.example.CardScanner.card.dto.CardStatusRequest;
import com.example.CardScanner.card.entity.CardAccessLevel;
import com.example.CardScanner.card.entity.CardStatus;
import com.example.CardScanner.card.service.CardService;
import com.example.CardScanner.user.dto.UserCreateRequest;
import com.example.CardScanner.user.dto.UserDTO;
import com.example.CardScanner.user.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminPageController {

    private final UserService userService;
    private final CardService cardService;

    public AdminPageController(UserService userService, CardService cardService) {
        this.userService = userService;
        this.cardService = cardService;
    }

    @GetMapping
    public String adminPage(Model model) {
        model.addAttribute("users", userService.getUsers());
        model.addAttribute("cards", cardService.getCards());
        return "admin";
    }

    // --- KARTY ---

    @PostMapping("/cards")
    public String createCard(@RequestParam CardAccessLevel accessLevel,
                             RedirectAttributes redirectAttributes) {
        try {
            CardAccessLevelRequest req = new CardAccessLevelRequest();
            req.setAccessLevel(accessLevel);
            CardDTO saved = cardService.saveCard(req);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Dodano kartę ID " + saved.getId() + ".");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/cards/{id}/prolong")
    public String prolongCard(@PathVariable Long id,
                              RedirectAttributes redirectAttributes) {
        try {
            CardDTO updated = cardService.updateValidToById(id);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Przedłużono ważność karty ID " + updated.getId() + ".");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/cards/{id}/status")
    public String updateCardStatus(@PathVariable Long id,
                                   @RequestParam CardStatus status,
                                   RedirectAttributes redirectAttributes) {
        try {
            CardStatusRequest req = new CardStatusRequest();
            req.setStatus(status);
            CardDTO updated = cardService.updateCardStatus(req);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Zmieniono status karty ID " + updated.getId() + " na " + updated.getStatus() + ".");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/cards/{id}/delete")
    public String deleteCard(@PathVariable Long id,
                             RedirectAttributes redirectAttributes) {
        try {
            cardService.deleteCardById(id);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Usunięto kartę o ID " + id + ".");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin";
    }

    // --- UŻYTKOWNICY ---

    @PostMapping("/users")
    public String createUser(@RequestParam String login,
                             @RequestParam String password,
                             RedirectAttributes redirectAttributes) {
        try {
            UserCreateRequest req = new UserCreateRequest();
            req.setLogin(login);
            req.setPassword(password);
            UserDTO saved = userService.saveUser(req);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Utworzono użytkownika " + saved.getLogin() + " (ID: " + saved.getId() + ").");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/users/assign-card")
    public String assignCard(@RequestParam Long userId,
                             @RequestParam Long cardId,
                             RedirectAttributes redirectAttributes) {
        try {
            UserDTO updated = userService.addCardForUser(userId, cardId);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Przypisano kartę ID " + updated.getCardId() + " do użytkownika ID " + updated.getId() + ".");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/users/{id}/delete")
    public String deleteUser(@PathVariable Long id,
                             RedirectAttributes redirectAttributes) {
        try {
            userService.deleteUserById(id);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Usunięto użytkownika o ID " + id + ".");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin";
    }
}