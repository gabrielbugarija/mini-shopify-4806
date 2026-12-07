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
     * Creates a shop run by the merchant with the given account id.
     */
    @Transactional
    public Shop createShop(String name, String description, String tagsText, Long ownerId) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Shop name is required");
        }
        if (ownerId == null) {
            throw new IllegalArgumentException("A shop needs an owner");
        }
        Shop shop = new Shop(name.trim(), description == null ? "" : description.trim(), ownerId);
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

    /** The shops run by one merchant, oldest first. */
    public List<Shop> getShopsOwnedBy(Long ownerId) {
        return shopRepo.findByOwnerIdOrderByIdAsc(ownerId);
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
     * The shop, if the given merchant runs it. Another merchant's shop gets the same 404
     * as a missing one, so merchants can't probe each other's shop ids.
     */
    public Shop getOwnedShop(Long id, Long ownerId) {
        return shopRepo.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No shop with id " + id));
    }

    /**
     * Deletes one of the merchant's shops along with its products and tags.
     */
    @Transactional
    public void deleteShop(Long id, Long ownerId) {
        shopRepo.delete(getOwnedShop(id, ownerId));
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

    /** Adds a product, with optional comma-separated categories, to one of the merchant's shops. */
    public Product addProductToShop(Long shopId, Long ownerId, String name, double price, int quantity,
                                    String tagsText) {
        return addProductToShop(shopId, ownerId, name, price, quantity, tagsText, null);
    }

    /** Same as above, with an optional picture link for the product. */
    @Transactional
    public Product addProductToShop(Long shopId, Long ownerId, String name, double price, int quantity,
                                    String tagsText, String imageUrl) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Product name is required");
        }
        if (price < 0) {
            throw new IllegalArgumentException("Price cannot be negative");
        }
        if (quantity < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative");
        }
        Shop shop = getOwnedShop(shopId, ownerId);
        Product product = new Product(name.trim(), price, quantity);
        parseTags(tagsText).forEach(product::addTag);
        product.setImageUrl(cleanImageUrl(imageUrl));
        shop.addProduct(product);
        shopRepo.save(shop);
        return product;
    }

    /**
     * Blank means "no picture". Anything else must be a normal web link (http or https).
     */
    static String cleanImageUrl(String imageUrl) {
        if (imageUrl == null || imageUrl.isBlank()) {
            return null;
        }
        String url = imageUrl.trim();
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            throw new IllegalArgumentException("Image URL must start with http:// or https://");
        }
        return url;
    }
}
