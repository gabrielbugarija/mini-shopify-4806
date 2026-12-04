package org.example;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/shops")
public class ShopController {

    private final ShopService shopService;

    public ShopController(ShopService shopService) {
        this.shopService = shopService;
    }

    @GetMapping
    public List<Shop> getShops() {
        return shopService.getAllShops();
    }

    @PostMapping
    public Shop createShop(
            @RequestParam String name,
            @RequestParam String description,
            @RequestParam String tagsText,
            @SessionAttribute(CurrentUser.SESSION_KEY) CurrentUser user) {
        return shopService.createShop(name, description, tagsText, user.id());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteShop(@PathVariable Long id,
                           @SessionAttribute(CurrentUser.SESSION_KEY) CurrentUser user) {
        shopService.deleteShop(id, user.id());
    }

    @GetMapping("/{id}")
    public Shop getShop(@PathVariable Long id) {
        return shopService.getShop(id);
    }

}
