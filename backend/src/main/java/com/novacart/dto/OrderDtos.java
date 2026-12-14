package com.novacart.dto;

import com.novacart.domain.enums.OrderStatus;
import com.novacart.domain.enums.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class OrderDtos {
    private OrderDtos() {}

    public record CartItemRequest(
        @NotNull Long productId,
        @NotNull @Min(1) Integer quantity
    ) {}

    public record CheckoutRequest(
        @NotEmpty @Valid List<CartItemRequest> items,
        @NotBlank String region,
        @NotBlank String shippingAddress,
        @NotBlank String shippingCity,
        @NotNull PaymentMethod paymentMethod,
        String couponCode
    ) {}

    public record CouponValidationResponse(
        boolean valid,
        String code,
        Integer discountPercent,
        BigDecimal discountAmount,
        String message
    ) {}

    public record OrderItemDto(
        Long id,
        Long productId,
        String productSku,
        String productName,
        String imageUrl,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal
    ) {}

    public record OrderDto(
        Long id,
        String orderNumber,
        Long customerId,
        String customerName,
        String customerEmail,
        String region,
        String shippingAddress,
        String shippingCity,
        OrderStatus status,
        BigDecimal subtotal,
        BigDecimal discountAmount,
        BigDecimal taxAmount,
        BigDecimal totalAmount,
        String couponCode,
        String transactionRef,
        String paymentMethod,
        String paymentStatus,
        LocalDateTime orderedAt,
        LocalDateTime deliveredAt,
        List<OrderItemDto> items
    ) {}

    public record OrderStatusUpdateRequest(
        @NotNull OrderStatus status
    ) {}
}
