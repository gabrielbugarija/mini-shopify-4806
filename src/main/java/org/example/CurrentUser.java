package org.example;

import jakarta.servlet.http.HttpSession;

import java.io.Serializable;
import java.util.Optional;

/** Who is signed in, kept in the HTTP session. Holds no password data. */
public record CurrentUser(Long id, String username, Role role) implements Serializable {

    static final String SESSION_KEY = "currentUser";

    static CurrentUser of(Account account) {
        return new CurrentUser(account.getId(), account.getUsername(), account.getRole());
    }

    static Optional<CurrentUser> from(HttpSession session) {
        if (session == null) {
            return Optional.empty();
        }
        return session.getAttribute(SESSION_KEY) instanceof CurrentUser user
                ? Optional.of(user) : Optional.empty();
    }

    public boolean isMerchant() {
        return role == Role.MERCHANT;
    }

    public boolean isShopper() {
        return role == Role.SHOPPER;
    }
}
