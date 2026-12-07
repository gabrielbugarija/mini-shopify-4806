package org.example;

import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class ProductService {

    private final ProductRepo productRepo;

    public ProductService(ProductRepo productRepo) {
        this.productRepo = productRepo;
    }

    public Product createProduct(String name, double price, int quantity) {
        return createProduct(name, price, quantity, null);
    }

    @Transactional
    public Product createProduct(String name, double price, int quantity, String tagsText) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Product name is required");
        }

        if (price < 0) {
            throw new IllegalArgumentException("Price cannot be negative");
        }

        if (quantity < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative");
        }

        Product product = new Product(name.trim(), price, quantity);
        ShopService.parseTags(tagsText).forEach(product::addTag);

        return productRepo.save(product);
    }

    public List<Product> getAllProducts() {
        return productRepo.findAll();
    }

    /** Searches product names using the same ranking rules as shop search. */
    public List<Product> search(String query) {
        return FuzzySearch.search(getAllProducts(), query,
                (product, term) -> FuzzySearch.matchScore(product.getName(), term));
    }

    public Product getProduct(Long id) {
        return productRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No product with id " + id
                ));
    }

    @Transactional
    public Product purchaseProduct(Long id, int amount) {

        Product product = getProduct(id);

        if (amount <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Purchase quantity must be greater than zero");
        }

        if (product.getQuantity() < amount) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Not enough stock available");
        }

        product.setQuantity(product.getQuantity() - amount);

        return productRepo.save(product);
    }

    /**
     * Buys every item in the cart, or nothing: all stock is checked before any is taken.
     */
    @Transactional
    public void checkout(Map<Long, Integer> items) {
        if (items.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Your cart is empty");
        }
        List<Product> products = new ArrayList<>();
        for (Map.Entry<Long, Integer> item : items.entrySet()) {
            Product product = productRepo.findById(item.getKey())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "A product in your cart is no longer available"));
            int amount = item.getValue();
            if (amount <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Purchase quantity must be greater than zero");
            }
            if (product.getQuantity() < amount) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Only " + product.getQuantity() + " of " + product.getName() + " left");
            }
            products.add(product);
        }
        for (Product product : products) {
            product.setQuantity(product.getQuantity() - items.get(product.getId()));
        }
        productRepo.saveAll(products);
    }


}