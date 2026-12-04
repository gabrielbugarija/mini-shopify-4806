package org.example;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:cart",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class CartTest {
    @Autowired MockMvc mvc;
    @Autowired ProductRepo products;
    @Autowired ProductService productService;

    MockHttpSession session;
    Product novel;
    Product mug;

    @BeforeEach
    void setUp() {
        products.deleteAll();
        novel = productService.createProduct("Novel", 12.50, 5);
        mug = productService.createProduct("Mug", 8.00, 2);
        session = new MockHttpSession();
    }

    // MockMvc leaves the servlet path empty by default; Tomcat sets it to the full path,
    // which is what InterfaceModeFilter checks. No signed-in user = shopper.
    private static RequestPostProcessor asTomcat() {
        return request -> {
            request.setServletPath(request.getRequestURI());
            return request;
        };
    }

    private ResultActions add(Product product, int amount) throws Exception {
        return mvc.perform(post("/cart/add").session(session).with(asTomcat())
                .param("productId", product.getId().toString()).param("amount", String.valueOf(amount)));
    }

    private Map<Long, Integer> cart() {
        return Cart.from(session).getItems();
    }

    private int stock(Product product) {
        return products.findById(product.getId()).orElseThrow().getQuantity();
    }

    @Test
    void addingTheSameProductTwiceAddsUp() throws Exception {
        add(novel, 2).andExpect(redirectedUrl("/products/" + novel.getId() + "/page"))
                .andExpect(flash().attribute("successMessage", "Added 2 × Novel to your cart."));
        add(novel, 1);
        add(mug, 1);

        assertEquals(Map.of(novel.getId(), 3, mug.getId(), 1), cart());
        assertEquals(5, stock(novel), "adding to the cart does not take stock");
    }

    @Test
    void cannotAddMoreThanStock() throws Exception {
        add(novel, 4);
        add(novel, 2).andExpect(flash().attribute("errorMessage", "Only 5 in stock and 4 already in your cart"));

        assertEquals(4, cart().get(novel.getId()));
    }

    @Test
    void cannotAddZero() throws Exception {
        add(novel, 0).andExpect(flash().attribute("errorMessage", "Quantity must be greater than zero"));

        assertTrue(cart().isEmpty());
    }

    @Test
    void checkoutBuysEverythingAndEmptiesCart() throws Exception {
        add(novel, 2);
        add(mug, 2);

        mvc.perform(post("/cart/checkout").session(session).with(asTomcat()))
                .andExpect(redirectedUrl("/cart"))
                .andExpect(flash().attribute("successMessage", "Order placed. 4 items purchased."));

        assertEquals(3, stock(novel));
        assertEquals(0, stock(mug));
        assertTrue(cart().isEmpty());
    }

    @Test
    void checkoutBuysNothingIfAnyItemIsShort() throws Exception {
        add(novel, 2);
        add(mug, 2);
        productService.purchaseProduct(mug.getId(), 1); // someone else bought a mug meanwhile

        mvc.perform(post("/cart/checkout").session(session).with(asTomcat()))
                .andExpect(flash().attribute("errorMessage", "Only 1 of Mug left"));

        assertEquals(5, stock(novel), "no novels taken when the mugs fail");
        assertEquals(1, stock(mug));
        assertEquals(2, cart().size(), "cart kept so the shopper can fix it");
    }

    @Test
    void checkoutWithEmptyCartFails() throws Exception {
        mvc.perform(post("/cart/checkout").session(session).with(asTomcat()))
                .andExpect(flash().attribute("errorMessage", "Your cart is empty"));
    }

    @Test
    void updateChangesQuantityAndRemoveDropsItem() throws Exception {
        add(novel, 1);
        add(mug, 1);

        mvc.perform(post("/cart/update").session(session).with(asTomcat())
                        .param("productId", novel.getId().toString()).param("amount", "3"))
                .andExpect(redirectedUrl("/cart"));
        mvc.perform(post("/cart/update").session(session).with(asTomcat())
                        .param("productId", mug.getId().toString()).param("amount", "9"))
                .andExpect(flash().attribute("errorMessage", "Only 2 of Mug in stock"));
        mvc.perform(post("/cart/remove").session(session).with(asTomcat())
                .param("productId", mug.getId().toString()));

        assertEquals(Map.of(novel.getId(), 3), cart());
    }

    @Test
    void cartPageListsItemsWithTotal() throws Exception {
        add(novel, 2);
        add(mug, 1);

        mvc.perform(get("/cart").session(session).with(asTomcat()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("total", 33.0))
                .andExpect(model().attribute("cartCount", 3));
    }

    @Test
    void cartDropsProductsDeletedSinceAdding() throws Exception {
        add(novel, 1);
        products.deleteById(novel.getId());

        mvc.perform(get("/cart").session(session).with(asTomcat()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("total", 0.0));
        assertTrue(cart().isEmpty());
    }
}
