package org.example;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;

/**
 * Business logic for shops.
 */
@Service
public class ShopService {

    private final ShopRepo shopRepo;

    public ShopService(ShopRepo shopRepo) {
        this.shopRepo = shopRepo;
    }

    /**
     * Creates a shop.
     */

    @Transactional
    public Shop createShop(String name, String description, String tagsText) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Shop name is required");
        }
        Shop shop = new Shop(name.trim(), description == null ? "" : description.trim());
        parseTags(tagsText).forEach(shop::addTag);
        try {
            return shopRepo.save(shop);
        } catch (DataIntegrityViolationException ex) {
            if (ex.getCause() instanceof ConstraintViolationException violation
                    && "PUBLIC.UX_SHOP_NAME".equalsIgnoreCase(violation.getConstraintName())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "A shop with that name already exists.", ex);
            }
            throw ex;
        }
    }

    public List<Shop> getAllShops() {
        return shopRepo.findAll();
    }

    public List<Shop> getRecentShops() {
        return shopRepo.findTop5ByOrderByIdDesc();
    }

    /** Ranks each shop by its best match across its name, tags, and description. */
    public List<Shop> search(String query) {
        return FuzzySearch.search(getAllShops(), query, ShopService::shopScore);
    }

    private static double shopScore(Shop shop, String query) {

        double score = FuzzySearch.matchScore(shop.getName(), query);

        if (score == 2.0) {
            return score;
        }

        for (String tag : shop.getTags()) {
            score = Math.max(score, FuzzySearch.matchScore(tag, query));
            if (score == 2.0) {
                return score;
            }
        }
        return Math.max(
                score,
                FuzzySearch.matchScore(shop.getDescription(), query)
        );
    }

    public Shop getShop(Long id) {
        return shopRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No shop with id " + id));
    }

    /**
     * Deletes a shop along with its products and tags.
     */
    @Transactional
    public void deleteShop(Long id) {
        shopRepo.delete(getShop(id));
    }

    static List<String> parseTags(String tagsText) {
        if (tagsText == null) {
            return List.of();
        }
        return Arrays.stream(tagsText.split(","))
                .map(String::trim)
                .map(String::toLowerCase)
                .filter(t -> !t.isEmpty())
                .distinct()
                .toList();
    }

    @Transactional
    public Product addProductToShop(Long shopId, String name, double price, int quantity) {
        return addProductToShop(shopId, name, price, quantity, null);
    }

    /** Adds a product with optional comma-separated categories from the merchant form. */
    @Transactional
    public Product addProductToShop(Long shopId, String name, double price, int quantity, String tagsText) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Product name is required");
        }
        if (price < 0) {
            throw new IllegalArgumentException("Price cannot be negative");
        }
        if (quantity < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative");
        }
        Shop shop = getShop(shopId);
        Product product = new Product(name.trim(), price, quantity);
        parseTags(tagsText).forEach(product::addTag);
        shop.addProduct(product);
        shopRepo.save(shop);
        return product;
    }
}
