package org.example;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:home-page")
@AutoConfigureMockMvc
@Transactional
class HomePageTest {
    @Autowired MockMvc mvc;
    @Autowired ShopRepo shops;
    @Autowired ProductService products;

    @Test
    void homeShowsFiveNewestShopsFirst() throws Exception {
        Shop[] created = new Shop[6];
        for (int i = 0; i < created.length; i++) {
            created[i] = shops.save(new Shop("Shop " + i));
        }
        mvc.perform(get("/"))
                .andExpect(model().attribute("shops", contains(
                        created[5], created[4], created[3], created[2], created[1])))
                .andExpect(content().string(containsString("Newest Shops")))
                .andExpect(content().string(not(containsString("Shop 0"))));
    }

    @Test
    void shopCardLinksToShopPageListingItsProducts() throws Exception {
        Shop shop = new Shop("Campus Books");
        Product book = new Product("Calculus Textbook", 15, 2);
        shop.addProduct(book);
        shops.saveAndFlush(shop);
        String shopPage = "/shops/" + shop.getId() + "/page";

        mvc.perform(get("/")).andExpect(content().string(containsString("href=\"" + shopPage + "\"")));
        mvc.perform(get(shopPage)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Campus Books")))
                .andExpect(content().string(containsString("href=\"/products/" + book.getId() + "/page\"")));
        mvc.perform(get("/shops/999999/page")).andExpect(status().isNotFound());
    }

    @Test
    void productShowsItsShopAcrossShopperPages() throws Exception {
        Shop shop = new Shop("Campus Books");
        Product book = new Product("Calculus Textbook", 15, 2);
        shop.addProduct(book);
        shops.saveAndFlush(shop);
        for (String path : new String[]{"/?q=Calculus", "/products/page", "/products/" + book.getId() + "/page"}) {
            mvc.perform(get(path)).andExpect(status().isOk())
                    .andExpect(content().string(containsString("Sold by Campus Books")));
        }
    }

    @Test
    void oneSearchFiltersShopsAndProductsTogether() throws Exception {
        Shop shop = shops.save(new Shop("Campus Store"));
        shops.save(new Shop("Toy Store"));
        Product book = products.createProduct("Campus Guide", 10, 1, "books");
        Product hoodie = products.createProduct("Campus Hoodie", 25, 1, "clothing");
        products.createProduct("Travel Guide", 10, 1, "books");
        mvc.perform(get("/").param("q", "  CAMP  "))
                .andExpect(model().attribute("shops", contains(shop)))
                .andExpect(model().attribute("products", org.hamcrest.Matchers.containsInAnyOrder(book, hoodie)));
    }

    @Test
    void homeRanksLiteralMatchesBeforeFuzzyMatchesForProductsAndShops() throws Exception {
        Product fuzzyProduct = products.createProduct("Campus Guide", 10, 1);
        Product literalProduct = products.createProduct("Camups Hoodie", 25, 1);
        products.createProduct("Travel Guide", 10, 1);
        Shop fuzzyShop = shops.save(new Shop("Campus Store"));
        Shop literalShop = shops.save(new Shop("Camups Market"));

        mvc.perform(get("/").param("q", "  CAMUPS  "))
                .andExpect(model().attribute("products", contains(literalProduct, fuzzyProduct)))
                .andExpect(model().attribute("shops", contains(literalShop, fuzzyShop)));
    }

    @Test
    void homeListsTaggedAndUntaggedProductsWithoutACategoryControl() throws Exception {
        Shop shop = shops.save(new Shop("Campus Books", "", 1L));
        mvc.perform(post("/merchant/shops/{id}/products", shop.getId())
                        .sessionAttr("interfaceMode", "merchant")
                        .sessionAttr(CurrentUser.SESSION_KEY, new CurrentUser(1L, "bob", Role.MERCHANT))
                        .param("name", "Calculus Textbook")
                        .param("price", "15").param("quantity", "2").param("tagsText", "Books, School"))
                .andExpect(redirectedUrl("/merchant/shops/" + shop.getId() + "/products"));
        products.createProduct("Campus Hoodie", 30, 1);
        mvc.perform(get("/")).andExpect(content().string(containsString("Campus Hoodie")))
                .andExpect(content().string(containsString("Calculus Textbook")))
                .andExpect(content().string(not(containsString("name=\"category\""))));
    }
}
