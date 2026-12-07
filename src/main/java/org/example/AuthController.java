package org.example;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

/** Sign-up, login and logout for shoppers and merchants. */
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
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            Account account = accountService.register(username, password, role);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Account created for " + account.getUsername() + ". You can log in now.");
            redirectAttributes.addFlashAttribute("username", account.getUsername());
            return "redirect:/login";
        } catch (ResponseStatusException ex) {
            model.addAttribute("errorMessage", ex.getReason());
            model.addAttribute("username", username);
            model.addAttribute("role", role == null ? Role.SHOPPER : role);
            return "register";
        }
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @PostMapping("/login")
    public String login(
            @RequestParam String username,
            @RequestParam String password,
            HttpServletRequest request,
            Model model) {
        Optional<Account> account = accountService.authenticate(username, password);
        if (account.isEmpty()) {
            model.addAttribute("errorMessage", "Incorrect username or password.");
            model.addAttribute("username", username);
            return "login";
        }
        CurrentUser user = CurrentUser.of(account.get());
        HttpSession session = request.getSession();
        // New session id on login, so an id handed out before login can't be reused to hijack it.
        request.changeSessionId();
        session.setAttribute(CurrentUser.SESSION_KEY, user);
        return user.isMerchant() ? "redirect:/merchant" : "redirect:/";
    }

    // POST so that a link or image on another page can't log someone out.
    @PostMapping("/logout")
    public String logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return "redirect:/";
    }
}
