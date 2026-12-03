package org.example;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:registration",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class RegistrationTest {
    @Autowired MockMvc mvc;
    @Autowired AccountService accountService;
    @Autowired AccountRepo accounts;

    @BeforeEach
    void clear() {
        accounts.deleteAll();
    }

    @Test
    void registersShopperAndMerchantWithHashedPasswords() {
        Account shopper = accountService.register("  Alice ", "password123", Role.SHOPPER);
        Account merchant = accountService.register("bob", "hunter2hunter2", Role.MERCHANT);

        assertEquals("alice", shopper.getUsername());
        assertEquals(Role.SHOPPER, shopper.getRole());
        assertEquals(Role.MERCHANT, merchant.getRole());
        assertNotEquals("password123", shopper.getPasswordHash());
        assertTrue(new BCryptPasswordEncoder().matches("password123", shopper.getPasswordHash()));
    }

    @Test
    void usernamesAreUniqueIgnoringCase() {
        accountService.register("alice", "password123", Role.SHOPPER);
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> accountService.register("ALICE", "otherpass99", Role.MERCHANT));
        assertEquals(409, ex.getStatusCode().value());
        assertEquals(1, accounts.count());
    }

    @Test
    void rejectsBadInput() {
        assertThrows(ResponseStatusException.class,
                () -> accountService.register("al", "password123", Role.SHOPPER));
        assertThrows(ResponseStatusException.class,
                () -> accountService.register("has space", "password123", Role.SHOPPER));
        assertThrows(ResponseStatusException.class,
                () -> accountService.register("alice", "short", Role.SHOPPER));
        assertThrows(ResponseStatusException.class,
                () -> accountService.register("alice", "password123", null));
        assertEquals(0, accounts.count());
    }

    @Test
    void registerPageCreatesAccount() throws Exception {
        mvc.perform(get("/register").param("role", "MERCHANT"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attribute("role", Role.MERCHANT));

        mvc.perform(post("/register")
                        .param("username", "carol").param("password", "password123").param("role", "MERCHANT"))
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("successMessage", "Account created for carol. You can log in now."))
                .andExpect(flash().attribute("username", "carol"));

        assertEquals(Role.MERCHANT, accounts.findByUsername("carol").orElseThrow().getRole());
    }

    @Test
    void registerPageShowsErrorAndKeepsInput() throws Exception {
        accountService.register("carol", "password123", Role.SHOPPER);
        mvc.perform(post("/register")
                        .param("username", "Carol").param("password", "password123").param("role", "MERCHANT"))
                .andExpect(view().name("register"))
                .andExpect(model().attribute("errorMessage", "That username is taken."))
                .andExpect(model().attribute("username", "Carol"))
                .andExpect(model().attribute("role", Role.MERCHANT));
        assertEquals(1, accounts.count());
    }

    @Test
    void passwordLengthLimitIs72Bytes() throws Exception {
        accountService.register("max", "a".repeat(72), Role.SHOPPER);
        assertTrue(accountService.authenticate("max", "a".repeat(72)).isPresent());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> accountService.register("toolong", "a".repeat(73), Role.SHOPPER));
        assertEquals(400, ex.getStatusCode().value());
        // 37 two-byte characters: under 72 characters but over 72 bytes.
        assertThrows(ResponseStatusException.class,
                () -> accountService.register("accents", "é".repeat(37), Role.SHOPPER));

        mvc.perform(post("/register")
                        .param("username", "dave").param("password", "a".repeat(100)).param("role", "SHOPPER"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attribute("errorMessage", "Password must be at most 72 characters."));
        assertTrue(accounts.findByUsername("dave").isEmpty());

        // Logging in with an over-long password is just a wrong password, not an error.
        assertTrue(accountService.authenticate("max", "a".repeat(100)).isEmpty());
    }
}
