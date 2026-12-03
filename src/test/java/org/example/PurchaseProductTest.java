package org.example;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:purchase",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class PurchaseProductTest {
    @Autowired MockMvc mvc;
    @Autowired ProductRepo products;
    @Autowired ProductService productService;

    Product product;

    @BeforeEach
    void setUp() {
        products.deleteAll();
        product = productService.createProduct("Novel", 12.5, 5);
    }

    private int stock() {
        return products.findById(product.getId()).orElseThrow().getQuantity();
    }

    // MockMvc leaves the servlet path empty by default; Tomcat sets it to the full path,
    // which is what InterfaceModeFilter checks. No session = shopper mode.
    private static RequestPostProcessor asShopper() {
        return request -> {
            request.setServletPath(request.getRequestURI());
            return request;
        };
    }

    @Test
    void purchaseReducesStock() throws Exception {
        mvc.perform(post("/products/{id}/purchase", product.getId()).param("amount", "2").with(asShopper()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(3));

        assertEquals(3, stock());
    }

    @Test
    void canBuyEntireStock() throws Exception {
        mvc.perform(post("/products/{id}/purchase", product.getId()).param("amount", "5").with(asShopper()))
                .andExpect(status().isOk());

        assertEquals(0, stock());
    }

    @Test
    void cannotBuyMoreThanStock() throws Exception {
        mvc.perform(post("/products/{id}/purchase", product.getId()).param("amount", "6").with(asShopper()))
                .andExpect(status().isBadRequest());

        assertEquals(5, stock());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rejectsZeroOrNegativeAmount(int amount) throws Exception {
        mvc.perform(post("/products/{id}/purchase", product.getId())
                        .param("amount", String.valueOf(amount)).with(asShopper()))
                .andExpect(status().isBadRequest());

        assertEquals(5, stock());
    }

    @Test
    void purchasingMissingProductIsNotFound() throws Exception {
        mvc.perform(post("/products/{id}/purchase", 9999).param("amount", "1").with(asShopper()))
                .andExpect(status().isNotFound());
    }

    @Test
    void productPageShowsSuccessAfterPurchase() throws Exception {
        mvc.perform(post("/products/{id}/purchase-page", product.getId()).param("amount", "2").with(asShopper()))
                .andExpect(redirectedUrl("/products/" + product.getId() + "/page"))
                .andExpect(flash().attribute("successMessage", "Purchase complete. Quantity bought: 2"));

        assertEquals(3, stock());
    }

    @Test
    void productPageShowsErrorWhenOutOfStock() throws Exception {
        mvc.perform(post("/products/{id}/purchase-page", product.getId()).param("amount", "6").with(asShopper()))
                .andExpect(redirectedUrl("/products/" + product.getId() + "/page"))
                .andExpect(flash().attribute("errorMessage", "Not enough stock available"));

        assertEquals(5, stock());
    }
}
