package org.example;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ShopRepo extends JpaRepository<Shop, Long> {
    List<Shop> findTop5ByOrderByIdDesc();

    List<Shop> findByOwnerIdOrderByIdAsc(Long ownerId);

    Optional<Shop> findByIdAndOwnerId(Long id, Long ownerId);
}
