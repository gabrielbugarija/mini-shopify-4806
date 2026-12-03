package org.example;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ShopRepo extends JpaRepository<Shop, Long> {
    java.util.List<Shop> findTop5ByOrderByIdDesc();

}
