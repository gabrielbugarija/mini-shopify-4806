package org.example;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

/** Sign-up pages for shoppers and merchants. */
@Controller
public class AuthController {

    private final AccountService accountService;

    public AuthController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/register")
    public String registerPage(@RequestParam(required = false) Role role, Model model) {
        model.addAttribute("role", role == null ? Role.SHOPPER : role);
        return "register";
    }

    @PostMapping("/register")
    public String register(
            @RequestParam String username,
            @RequestParam String password,
            @RequestParam(required = false) Role role,
            Model model) {
        model.addAttribute("username", username);
        model.addAttribute("role", role == null ? Role.SHOPPER : role);
        try {
            Account account = accountService.register(username, password, role);
            model.addAttribute("successMessage",
                    "Account created for " + account.getUsername() + ".");
            model.addAttribute("username", "");
        } catch (ResponseStatusException ex) {
            model.addAttribute("errorMessage", ex.getReason());
        }
        return "register";
    }
}
