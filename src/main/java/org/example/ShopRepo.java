package org.example;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ShopRepo extends JpaRepository<Shop, Long> {

    // Spring Data builds the query from the method name: the shop whose products list contains this product id.
    Optional<Shop> findByProducts_Id(Long productId);
}
