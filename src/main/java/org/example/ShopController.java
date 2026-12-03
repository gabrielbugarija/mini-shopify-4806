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
            @RequestParam String tagsText){

        return shopService.createShop(name, description, tagsText);
        }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteShop(@PathVariable Long id) {
        shopService.deleteShop(id);
    }

    @GetMapping("/{id}")
    public Shop getShop(
            @RequestParam Long id
    ){
        return shopService.getShop(id);
    }

}
