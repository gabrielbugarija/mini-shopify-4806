package org.example;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Makes the signed-in user available to every page as ${currentUser} (null when signed out). */
@ControllerAdvice
public class CurrentUserAdvice {

    @ModelAttribute("currentUser")
    public CurrentUser currentUser(HttpServletRequest request) {
        return CurrentUser.from(request.getSession(false)).orElse(null);
    }

    /** Units in the shopper's cart, for the header link. */
    @ModelAttribute("cartCount")
    public int cartCount(HttpServletRequest request) {
        var session = request.getSession(false);
        return session != null && session.getAttribute(Cart.SESSION_KEY) instanceof Cart cart ? cart.getCount() : 0;
    }
}
