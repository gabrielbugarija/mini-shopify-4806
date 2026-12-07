package org.example;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Controller
public class CartController {

    private final ProductService productService;

    public CartController(ProductService productService) {
        this.productService = productService;
    }

    /** One row of the cart page. */
    public static class CartLine {
        private final Product product;
        private final int quantity;

        CartLine(Product product, int quantity) {
            this.product = product;
            this.quantity = quantity;
        }

        public Product getProduct() { return product; }

        public int getQuantity() { return quantity; }

        public double getLineTotal() { return product.getPrice() * quantity; }
    }

    @GetMapping("/cart")
    public String cart(HttpSession session, Model model) {
        Cart cart = Cart.from(session);
        List<CartLine> lines = new ArrayList<>();
        for (Map.Entry<Long, Integer> item : Map.copyOf(cart.getItems()).entrySet()) {
            try {
                lines.add(new CartLine(productService.getProduct(item.getKey()), item.getValue()));
            } catch (ResponseStatusException deleted) {
                cart.set(item.getKey(), 0); // the merchant removed it since it was added
            }
        }
        lines.sort((a, b) -> a.getProduct().getName().compareToIgnoreCase(b.getProduct().getName()));
        model.addAttribute("lines", lines);
        model.addAttribute("total", lines.stream().mapToDouble(CartLine::getLineTotal).sum());
        return "cart";
    }

    @PostMapping("/cart/add")
    public String add(@RequestParam Long productId, @RequestParam int amount,
                      HttpSession session, RedirectAttributes redirectAttributes) {
        Product product = productService.getProduct(productId);
        Cart cart = Cart.from(session);
        int inCart = cart.quantityOf(productId);
        if (amount <= 0) {
            redirectAttributes.addFlashAttribute("errorMessage", "Quantity must be greater than zero");
        } else if (inCart + amount > product.getQuantity()) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Only " + product.getQuantity() + " in stock" + (inCart > 0 ? " and " + inCart + " already in your cart" : ""));
        } else {
            cart.add(productId, amount);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Added " + amount + " × " + product.getName() + " to your cart.");
        }
        return "redirect:/products/" + productId + "/page";
    }

    @PostMapping("/cart/update")
    public String update(@RequestParam Long productId, @RequestParam int amount,
                         HttpSession session, RedirectAttributes redirectAttributes) {
        Cart cart = Cart.from(session);
        if (amount > 0) {
            Product product = productService.getProduct(productId);
            if (amount > product.getQuantity()) {
                redirectAttributes.addFlashAttribute("errorMessage",
                        "Only " + product.getQuantity() + " of " + product.getName() + " in stock");
                return "redirect:/cart";
            }
        }
        cart.set(productId, amount);
        return "redirect:/cart";
    }

    @PostMapping("/cart/remove")
    public String remove(@RequestParam Long productId, HttpSession session) {
        Cart.from(session).set(productId, 0);
        return "redirect:/cart";
    }

    @PostMapping("/cart/checkout")
    public String checkout(HttpSession session, RedirectAttributes redirectAttributes) {
        Cart cart = Cart.from(session);
        try {
            int count = cart.getCount();
            productService.checkout(cart.getItems());
            cart.clear();
            redirectAttributes.addFlashAttribute("successMessage",
                    "Order placed. " + count + (count == 1 ? " item" : " items") + " purchased.");
        } catch (ResponseStatusException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getReason());
        }
        return "redirect:/cart";
    }
}
