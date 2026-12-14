package com.novacart.repository;

import com.novacart.domain.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    Optional<Product> findBySkuIgnoreCase(String sku);
    List<Product> findByActiveTrueOrderByFeaturedDescCreatedAtDesc();
    List<Product> findAllByOrderByCreatedAtDesc();
}
