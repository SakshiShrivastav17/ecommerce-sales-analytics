package com.novacart.controller;

import com.novacart.domain.entity.User;
import com.novacart.dto.OrderDtos.*;
import com.novacart.service.AuthService;
import com.novacart.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api")
public class OrderController {

    private final OrderService orderService;
    private final AuthService authService;

    public OrderController(OrderService orderService, AuthService authService) {
        this.orderService = orderService;
        this.authService = authService;
    }

    @GetMapping("/coupons/validate")
    public CouponValidationResponse validateCoupon(
        @RequestParam String code,
        @RequestParam BigDecimal subtotal
    ) {
        return orderService.validateCoupon(code, subtotal);
    }

    @PostMapping("/orders/checkout")
    public ResponseEntity<OrderDto> checkout(
        @Valid @RequestBody CheckoutRequest req,
        Authentication authentication
    ) {
        User customer = authService.getByEmail(authentication.getName());
        return ResponseEntity.ok(orderService.checkout(customer, req));
    }

    @GetMapping("/orders/my")
    public List<OrderDto> myOrders(Authentication authentication) {
        User customer = authService.getByEmail(authentication.getName());
        return orderService.listMyOrders(customer);
    }

    @GetMapping("/orders")
    @PreAuthorize("hasRole('ADMIN')")
    public List<OrderDto> allOrders() {
        return orderService.listAllOrders();
    }

    @PatchMapping("/orders/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public OrderDto updateStatus(@PathVariable Long id, @Valid @RequestBody OrderStatusUpdateRequest req) {
        return orderService.updateOrderStatus(id, req.status());
    }
}
