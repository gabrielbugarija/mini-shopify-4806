package org.example;

import jakarta.servlet.http.HttpSession;

import java.io.Serializable;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A shopper's cart: product id -> quantity, kept in the HTTP session.
 * shortcut: lost on logout or session expiry, move to a table if carts must survive that.
 */
public class Cart implements Serializable {

    static final String SESSION_KEY = "cart";

    private final Map<Long, Integer> items = new LinkedHashMap<>();

    static Cart from(HttpSession session) {
        if (session.getAttribute(SESSION_KEY) instanceof Cart cart) {
            return cart;
        }
        Cart cart = new Cart();
        session.setAttribute(SESSION_KEY, cart);
        return cart;
    }

    public void add(Long productId, int amount) {
        items.merge(productId, amount, Integer::sum);
    }

    /** Sets a product's quantity; zero or less removes it. */
    public void set(Long productId, int amount) {
        if (amount <= 0) {
            items.remove(productId);
        } else {
            items.put(productId, amount);
        }
    }

    public int quantityOf(Long productId) {
        return items.getOrDefault(productId, 0);
    }

    public Map<Long, Integer> getItems() {
        return Collections.unmodifiableMap(items);
    }

    /** Total number of units, for the header badge. */
    public int getCount() {
        return items.values().stream().mapToInt(Integer::intValue).sum();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public void clear() {
        items.clear();
    }
}
