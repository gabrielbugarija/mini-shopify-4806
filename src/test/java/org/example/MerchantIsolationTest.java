package org.example;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Merchants only see and change their own shops. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:merchant-isolation",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class MerchantIsolationTest {
    @Autowired MockMvc mvc;
    @Autowired AccountService accountService;
    @Autowired AccountRepo accounts;
    @Autowired ShopRepo shops;
    @Autowired ProductRepo products;

    MockHttpSession alice;
    MockHttpSession bob;
    Shop aliceShop;
    Shop bobShop;

    @BeforeEach
    void setUp() throws Exception {
        shops.deleteAll();
        accounts.deleteAll();
        accountService.register("alice", "password123", Role.MERCHANT);
        accountService.register("bob", "password456", Role.MERCHANT);
        alice = logIn("alice", "password123");
        bob = logIn("bob", "password456");
        mvc.perform(post("/merchant/shops/create").session(alice).param("name", "Alice Books"));
        mvc.perform(post("/merchant/shops/create").session(bob).param("name", "Bob Toys"));
        aliceShop = shops.findAll().stream().filter(s -> s.getName().equals("Alice Books")).findFirst().orElseThrow();
        bobShop = shops.findAll().stream().filter(s -> s.getName().equals("Bob Toys")).findFirst().orElseThrow();
    }

    private MockHttpSession logIn(String username, String password) throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(post("/login").session(session).param("username", username).param("password", password));
        // Opening the dashboard turns on merchant mode, which InterfaceModeFilter needs for writes.
        mvc.perform(get("/merchant").session(session));
        return session;
    }

    @Test
    void dashboardListsOnlyOwnShops() throws Exception {
        mvc.perform(get("/merchant").session(alice))
                .andExpect(model().attribute("shops", contains(hasProperty("name", is("Alice Books")))));
        mvc.perform(get("/merchant").session(bob))
                .andExpect(model().attribute("shops", contains(hasProperty("name", is("Bob Toys")))));
    }

    @Test
    void cannotOpenAnotherMerchantsShop() throws Exception {
        mvc.perform(get("/merchant/shops/{id}/products", aliceShop.getId()).session(bob))
                .andExpect(status().isNotFound());
        mvc.perform(get("/merchant/shops/{id}/products", aliceShop.getId()).session(alice))
                .andExpect(status().isOk());
    }

    @Test
    void cannotAddProductsToAnotherMerchantsShop() throws Exception {
        mvc.perform(post("/merchant/shops/{id}/products", aliceShop.getId()).session(bob)
                        .param("name", "Fake").param("price", "1").param("quantity", "1"))
                .andExpect(status().isNotFound());
        assertEquals(0, products.count());
    }

    @Test
    void cannotDeleteAnotherMerchantsShop() throws Exception {
        mvc.perform(post("/merchant/shops/{id}/delete", aliceShop.getId()).session(bob))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/shops/{id}", aliceShop.getId()).session(bob))
                .andExpect(status().isNotFound());
        assertTrue(shops.existsById(aliceShop.getId()));

        mvc.perform(delete("/shops/{id}", aliceShop.getId()).session(alice))
                .andExpect(status().isNoContent());
        assertTrue(shops.findById(aliceShop.getId()).isEmpty());
    }

    @Test
    void signedOutVisitorsAreSentToLogin() throws Exception {
        MockHttpSession anonymous = new MockHttpSession();
        mvc.perform(get("/merchant").session(anonymous)).andExpect(redirectedUrl("/login"));
        // A refused visit must not switch the session into merchant mode.
        assertNull(anonymous.getAttribute("interfaceMode"));
        mvc.perform(post("/shops").param("name", "Sneaky").param("description", "").param("tagsText", ""))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/merchant/shops/{id}/delete", aliceShop.getId()))
                .andExpect(status().isUnauthorized());
        assertEquals(2, shops.count());
    }

    @Test
    void shoppersCannotManageShops() throws Exception {
        accountService.register("carol", "password789", Role.SHOPPER);
        MockHttpSession carol = logIn("carol", "password789");
        mvc.perform(get("/merchant").session(carol)).andExpect(status().isForbidden());
        mvc.perform(post("/merchant/shops/create").session(carol).param("name", "Carol Cakes"))
                .andExpect(status().isForbidden());
        assertEquals(2, shops.count());
    }
}
