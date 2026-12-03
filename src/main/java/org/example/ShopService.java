package org.example;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.Comparator;
import java.util.Locale;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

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

    /**
     * Finds the shop that sells a product. Empty if the product was created without a shop.
     */
    public Optional<Shop> findShopForProduct(Long productId) {
        return shopRepo.findByProducts_Id(productId);
    }

    /**
     * Finds shops whose name, description, or tags contain the query (case-insensitive).
     * A blank or null query returns every shop.
     */

    private static final double SIMILARITY_THRESHOLD = 0.75;


    public List<Shop> search(String query) {

        if (query == null || query.isBlank()) {
            return getAllShops();
        }

        String normalizedQuery = query.trim().toLowerCase(Locale.ROOT);

        return shopRepo.findAll().stream()
                .map(shop -> new SearchResult(
                        shop, shopScore(shop, normalizedQuery)))
                .filter(result -> result.score() >= SIMILARITY_THRESHOLD)
                .sorted(Comparator.comparingDouble(
                        SearchResult::score).reversed())
                .map(SearchResult::shop)
                .toList();
    }

    private record SearchResult(Shop shop, double score) {}

    private static double shopScore(Shop shop, String query) {

        double score = matchScore(shop.getName(), query);

        if (score == 2.0) {
            return score;
        }

        for (String tag : shop.getTags()) {
            score = Math.max(score, matchScore(tag, query));
            if (score == 2.0) {
                return score;
            }
        }
        return Math.max(
                score,
                matchScore(shop.getDescription(), query)
        );
    }

    private static double matchScore(String text, String query) {
        if (text == null || text.isBlank()) {
            return 0.0;
        }

        text = text.toLowerCase(Locale.ROOT);

        if (text.contains(query)) {
            return 2.0;
        }

        if (query.length() < 3) {
            return 0.0;
        }

        double score = CharacterFrequency.similarity(text, query);

        for (String word : text.split("[^\\p{L}\\p{N}]+")) {
            if (!word.isEmpty()) {
                score = Math.max(score, CharacterFrequency.similarity(word, query));
            }
            if (score == 1.0) {
                break;
            }
        }
        return score;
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

    public Product addProductToShop(Long shopId, String name, double price, int quantity) {
        return addProductToShop(shopId, name, price, quantity, null);
    }

    @Transactional
    public Product addProductToShop(Long shopId, String name, double price, int quantity, String imageUrl) {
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
