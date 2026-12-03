package org.example;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/** Enrolls shoppers and merchants. */
@Service
public class AccountService {

    static final int MIN_PASSWORD_LENGTH = 8;
    // BCrypt only reads the first 72 bytes, and Spring's encoder throws on anything longer.
    static final int MAX_PASSWORD_BYTES = 72;
    private static final Pattern USERNAME = Pattern.compile("[a-z0-9._-]{3,30}");

    private final AccountRepo accountRepo;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    // Checked when the username doesn't exist, so a wrong username takes as long as a wrong password.
    private final String unknownUserHash = passwordEncoder.encode("no-such-account");

    public AccountService(AccountRepo accountRepo) {
        this.accountRepo = accountRepo;
    }

    /** The account if the username and password match; empty otherwise, without saying which was wrong. */
    @Transactional(readOnly = true)
    public Optional<Account> authenticate(String username, String password) {
        Optional<Account> account = accountRepo.findByUsername(normalizeUsername(username));
        String hash = account.map(Account::getPasswordHash).orElse(unknownUserHash);
        // BCrypt ignores bytes past 72, so a longer password would match its first 72 bytes: refuse it,
        // still hashing once so the response takes as long as any other wrong password.
        if (password != null && password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            passwordEncoder.matches("", hash);
            return Optional.empty();
        }
        boolean matches = password != null && passwordEncoder.matches(password, hash);
        return matches ? account : Optional.empty();
    }

    /** Usernames are case-insensitive: "Alice" and "alice" are the same account. */
    static String normalizeUsername(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    @Transactional
    public Account register(String username, String password, Role role) {
        String name = normalizeUsername(username);
        if (!USERNAME.matcher(name).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Username must be 3-30 characters: letters, numbers, dots, dashes or underscores.");
        }
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Password must be at most " + MAX_PASSWORD_BYTES + " characters.");
        }
        if (role == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose shopper or merchant.");
        }
        if (accountRepo.existsByUsername(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That username is taken.");
        }
        try {
            return accountRepo.saveAndFlush(new Account(name, passwordEncoder.encode(password), role));
        } catch (DataIntegrityViolationException ex) {
            // Two sign-ups for the same name at once: the unique column catches the loser.
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That username is taken.", ex);
        }
    }
}
