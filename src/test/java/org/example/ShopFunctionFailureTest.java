package org.example;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "SHOP_FUNCTION_URL=http://127.0.0.1:0",
        "spring.datasource.url=jdbc:h2:mem:shop-function-failure",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class ShopFunctionFailureTest {
    @Autowired MockMvc mvc;
    @Autowired ShopRepo shops;

    @Test
    void unavailableFunctionPreservesMerchantInputWithoutSaving() throws Exception {
        long before = shops.count();
        mvc.perform(post("/merchant/shops/create").sessionAttr("interfaceMode", "merchant")
                        .param("name", " Campus Books ").param("description", "Student bookstore")
                        .param("tagsText", "Books, Art, books"))
                .andExpect(view().name("create-shop"))
                .andExpect(model().attribute("name", " Campus Books "))
                .andExpect(model().attribute("description", "Student bookstore"))
                .andExpect(model().attribute("tagsText", "Books, Art, books"))
                .andExpect(model().attribute("errorMessage", "Could not prepare your shop. Please try again."));
        assertEquals(before, shops.count());
    }
}
