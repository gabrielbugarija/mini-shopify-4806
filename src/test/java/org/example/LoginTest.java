package org.example;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:login",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class LoginTest {
    @Autowired MockMvc mvc;
    @Autowired AccountService accountService;
    @Autowired AccountRepo accounts;

    @BeforeEach
    void setUp() {
        accounts.deleteAll();
        accountService.register("alice", "password123", Role.SHOPPER);
        accountService.register("bob", "password456", Role.MERCHANT);
    }

    @Test
    void authenticateChecksPassword() {
        assertTrue(accountService.authenticate("ALICE ", "password123").isPresent());
        assertTrue(accountService.authenticate("alice", "wrongpass").isEmpty());
        assertTrue(accountService.authenticate("nobody", "password123").isEmpty());
        assertTrue(accountService.authenticate("alice", null).isEmpty());
    }

    @Test
    void shopperLoginGoesToShopsAndRemembersUser() throws Exception {
        MvcResult result = mvc.perform(post("/login").param("username", "alice").param("password", "password123"))
                .andExpect(redirectedUrl("/"))
                .andReturn();
        CurrentUser user = (CurrentUser) result.getRequest().getSession().getAttribute(CurrentUser.SESSION_KEY);
        assertEquals("alice", user.username());
        assertEquals(Role.SHOPPER, user.role());
    }

    @Test
    void merchantLoginGoesToDashboard() throws Exception {
        mvc.perform(post("/login").param("username", "bob").param("password", "password456"))
                .andExpect(redirectedUrl("/merchant"));
    }

    @Test
    void loginChangesSessionId() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String before = session.getId();
        mvc.perform(post("/login").session(session).param("username", "alice").param("password", "password123"));
        assertNotEquals(before, session.getId());
    }

    @Test
    void wrongPasswordShowsGenericError() throws Exception {
        MvcResult result = mvc.perform(post("/login").param("username", "alice").param("password", "nope12345"))
                .andExpect(view().name("login"))
                .andExpect(model().attribute("errorMessage", "Incorrect username or password."))
                .andExpect(model().attribute("username", "alice"))
                .andReturn();
        assertNull(result.getRequest().getSession().getAttribute(CurrentUser.SESSION_KEY));
    }

    @Test
    void headerShowsWhoIsSignedIn() throws Exception {
        mvc.perform(get("/"))
                .andExpect(content().string(containsString("Log in")))
                .andExpect(content().string(not(containsString("Signed in as"))));

        MockHttpSession session = new MockHttpSession();
        mvc.perform(post("/login").session(session).param("username", "bob").param("password", "password456"));
        mvc.perform(get("/").session(session))
                .andExpect(model().attribute("currentUser", new CurrentUser(
                        accounts.findByUsername("bob").orElseThrow().getId(), "bob", Role.MERCHANT)))
                .andExpect(content().string(containsString("Signed in as")))
                .andExpect(content().string(containsString("(merchant)")));
    }

    @Test
    void logoutEndsSession() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(post("/login").session(session).param("username", "alice").param("password", "password123"));
        mvc.perform(post("/logout").session(session))
                .andExpect(redirectedUrl("/"));
        assertTrue(session.isInvalid());
    }
}
