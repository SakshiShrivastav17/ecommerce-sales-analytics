package com.novacart.repository;

import com.novacart.domain.entity.Wishlist;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface WishlistRepository extends JpaRepository<Wishlist, Long> {
    List<Wishlist> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    Optional<Wishlist> findByCustomerIdAndProductId(Long customerId, Long productId);
}
