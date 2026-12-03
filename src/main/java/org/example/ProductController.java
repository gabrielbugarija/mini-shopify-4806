package org.example;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import java.util.List;

@RestController
@RequestMapping("/products")
public class ProductController {

    private final ProductService productService;
    private final ShopService shopService;

    public ProductController(ProductService productService, ShopService shopService) {
        this.productService = productService;
        this.shopService = shopService;
    }

    @PostMapping
    public Product createProduct(
            @RequestParam String name,
            @RequestParam double price,
            @RequestParam int quantity,
            @RequestParam(required = false) String tagsText) {

        return productService.createProduct(name, price, quantity, tagsText);
    }

    @GetMapping
    public List<Product> getAllProducts() {
        return productService.getAllProducts();
    }

    @GetMapping("/{id}")
    public Product getProduct(@PathVariable Long id) {
        return productService.getProduct(id);
    }

    @GetMapping("/page")
    public ModelAndView productsPage() {
        ModelAndView model = new ModelAndView("products");
        model.addObject("products", productService.getAllProducts());
        return model;
    }

    @GetMapping("/{id}/page")
    public ModelAndView productPage(@PathVariable Long id) {
        ModelAndView model = new ModelAndView("product-details");
        model.addObject("product", productService.getProduct(id));

        // The shop selling this product (null if none) and up to 4 of its other products
        Shop shop = shopService.findShopForProduct(id).orElse(null);
        model.addObject("shop", shop);
        model.addObject("moreFromShop", shop == null ? List.of() : shop.getProducts().stream()
                .filter(p -> !p.getId().equals(id))
                .limit(4)
                .toList());
        return model;
    }

    @PostMapping("/{id}/purchase")
    public Product purchaseProduct(
            @PathVariable Long id, @RequestParam int amount) {
        return productService.purchaseProduct(id,amount);
    }

}