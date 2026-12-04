package org.example;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Entity
public class Shop {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(length = 1000)
    private String description;

    // The merchant account that runs this shop. Null for shops made before shops had owners;
    // no merchant can see or change those.
    @Column(name = "owner_id")
    private Long ownerId;

    // Categories
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "shop_tags", joinColumns = @JoinColumn(name = "shop_id"))
    @Column(name = "tag")
    private Set<String> tags = new LinkedHashSet<>();

    // Product owns the shop_id foreign key. Keep both sides in sync when adding or removing a product.
    @OneToMany(mappedBy = "shop", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Product> products = new ArrayList<>();

    protected Shop() {} // Required by JPA

    public Shop(String name) {
        this(name, "");
    }

    public Shop(String name, String description) {
        this(name, description, null);
    }

    public Shop(String name, String description, Long ownerId) {
        this.name = name;
        this.description = description;
        this.ownerId = ownerId;
    }

    public void addProduct(Product product) {
        products.add(product);
        product.setShop(this);
    }

    public void removeProduct(Product product) {
        if (products.remove(product)) {
            product.setShop(null);
        }
    }

    public void addTag(String tag) {
        tags.add(tag);
    }

    public List<Product> getProducts() {
        return products;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    // Kept out of the public JSON so the API doesn't reveal account ids.
    @JsonIgnore
    public Long getOwnerId() {
        return ownerId;
    }

    public Set<String> getTags() {
        return tags;
    }
}
