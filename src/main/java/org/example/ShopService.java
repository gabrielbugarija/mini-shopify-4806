package org.example;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;

/**
 * Business logic for shops.
 */
@Service
public class ShopService {

    private final ShopRepo shopRepo;
    private final String functionUrl;
    private final RestClient client;

    public ShopService(ShopRepo shopRepo) {
        this(shopRepo, "");
    }

    @Autowired
    public ShopService(ShopRepo shopRepo, @Value("${SHOP_FUNCTION_URL:}") String functionUrl) {
        this.shopRepo = shopRepo;
        this.functionUrl = functionUrl.trim();
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(15000);
        this.client = RestClient.builder().requestFactory(factory).build();
    }

    /**
     * Creates a shop.
     */

    @Transactional
    public Shop createShop(String name, String description, String tagsText) {
        PreparedShop prepared = prepareShop(name, description, tagsText);
        Shop shop = new Shop(prepared.name(), prepared.description());
        prepared.tags().forEach(shop::addTag);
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

    private record ShopInput(String name, String description, String tagsText) {}
    private record PreparedShop(String name, String description, List<String> tags) {}

    private PreparedShop prepareShop(String name, String description, String tagsText) {
        if (functionUrl.isEmpty()) {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("Shop name is required");
            }
            return new PreparedShop(name.trim(), description == null ? "" : description.trim(), parseTags(tagsText));
        }

        String failureMessage = "Could not prepare your shop. Please try again.";
        try {
            PreparedShop prepared = client.post().uri(functionUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new ShopInput(name, description, tagsText))
                    .retrieve().body(PreparedShop.class);
            if (prepared == null || prepared.name() == null || prepared.name().isBlank()
                    || prepared.description() == null || prepared.tags() == null
                    || prepared.tags().stream().anyMatch(tag -> tag == null || tag.isBlank())) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, failureMessage);
            }
            return prepared;
        } catch (HttpClientErrorException.BadRequest ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Check the shop name and try again.", ex);
        } catch (RestClientException | IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, failureMessage, ex);
        }
    }

    public List<Shop> getAllShops() {
        return shopRepo.findAll();
    }

    /**
     * Finds shops whose name, description, or tags contain the query (case-insensitive).
     * A blank or null query returns every shop.
     */
    public List<Shop> search(String query) {
        if (query == null || query.isBlank()) {
            return getAllShops();
        }
        String q = query.trim().toLowerCase();
        return shopRepo.findAll().stream()
                .filter(shop -> contains(shop.getName(), q)
                        || contains(shop.getDescription(), q)
                        || shop.getTags().stream().anyMatch(tag -> contains(tag, q)))
                .toList();
    }

    private static boolean contains(String text, String lowerQuery) {
        return text != null && text.toLowerCase().contains(lowerQuery);
    }

    public Shop getShop(Long id) {
        return shopRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No shop with id " + id));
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
        shop.addProduct(product);
        shopRepo.save(shop);
        return product;
    }
}
