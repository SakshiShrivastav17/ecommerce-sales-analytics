package com.novacart.repository;

import com.novacart.domain.entity.Order;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    @EntityGraph(attributePaths = {"items", "items.product", "transaction", "customer"})
    List<Order> findByCustomerIdOrderByOrderedAtDesc(Long customerId);

    @EntityGraph(attributePaths = {"items", "items.product", "transaction", "customer"})
    List<Order> findAllByOrderByOrderedAtDesc();

    @EntityGraph(attributePaths = {"items", "items.product", "transaction", "customer"})
    Optional<Order> findById(Long id);

    Optional<Order> findByOrderNumber(String orderNumber);
}
