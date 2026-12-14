package com.novacart.service;

import com.novacart.domain.entity.*;
import com.novacart.domain.enums.OrderStatus;
import com.novacart.domain.enums.PaymentStatus;
import com.novacart.dto.OrderDtos.*;
import com.novacart.exception.ApiException;
import com.novacart.repository.CouponRepository;
import com.novacart.repository.OrderRepository;
import com.novacart.repository.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {

    private static final BigDecimal TAX_RATE = new BigDecimal("0.08");

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final CouponRepository couponRepository;

    public OrderService(
        OrderRepository orderRepository,
        ProductRepository productRepository,
        CouponRepository couponRepository
    ) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.couponRepository = couponRepository;
    }

    public CouponValidationResponse validateCoupon(String code, BigDecimal subtotal) {
        if (code == null || code.isBlank()) {
            return new CouponValidationResponse(false, "", 0, BigDecimal.ZERO, "Enter a coupon code");
        }
        Coupon coupon = couponRepository.findByCodeIgnoreCase(code.trim()).orElse(null);
        if (coupon == null || !Boolean.TRUE.equals(coupon.getActive())) {
            return new CouponValidationResponse(false, code.trim().toUpperCase(), 0, BigDecimal.ZERO, "Invalid or inactive coupon code");
        }
        if (coupon.getExpiresAt() != null && coupon.getExpiresAt().isBefore(LocalDateTime.now())) {
            return new CouponValidationResponse(false, coupon.getCode(), 0, BigDecimal.ZERO, "Coupon has expired");
        }
        if (subtotal.compareTo(coupon.getMinOrderAmount()) < 0) {
            return new CouponValidationResponse(
                false, coupon.getCode(), coupon.getDiscountPercent(), BigDecimal.ZERO,
                "Minimum order amount of $" + coupon.getMinOrderAmount() + " required"
            );
        }
        BigDecimal discount = subtotal
            .multiply(BigDecimal.valueOf(coupon.getDiscountPercent()))
            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        return new CouponValidationResponse(
            true, coupon.getCode(), coupon.getDiscountPercent(), discount,
            coupon.getDiscountPercent() + "% discount applied"
        );
    }

    @Transactional
    public OrderDto checkout(User customer, CheckoutRequest req) {
        String region = AuthService.normalizeRegion(req.region());

        Order order = new Order();
        order.setOrderNumber("ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        order.setCustomer(customer);
        order.setRegion(region);
        order.setShippingAddress(req.shippingAddress().trim());
        order.setShippingCity(req.shippingCity().trim());
        order.setStatus(OrderStatus.CONFIRMED);
        order.setOrderedAt(LocalDateTime.now());

        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItemRequest itemReq : req.items()) {
            Product product = productRepository.findById(itemReq.productId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found: " + itemReq.productId()));

            if (!Boolean.TRUE.equals(product.getActive())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Product is unavailable: " + product.getName());
            }
            if (product.getStockQuantity() < itemReq.quantity()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Insufficient stock for " + product.getName());
            }

            product.setStockQuantity(product.getStockQuantity() - itemReq.quantity());
            productRepository.save(product);

            BigDecimal lineTotal = product.getUnitPrice().multiply(BigDecimal.valueOf(itemReq.quantity()));
            subtotal = subtotal.add(lineTotal);

            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setProduct(product);
            item.setQuantity(itemReq.quantity());
            item.setUnitPrice(product.getUnitPrice());
            item.setUnitCost(product.getCostPrice());
            item.setLineTotal(lineTotal);
            order.getItems().add(item);
        }

        BigDecimal discount = BigDecimal.ZERO;
        if (req.couponCode() != null && !req.couponCode().isBlank()) {
            CouponValidationResponse couponRes = validateCoupon(req.couponCode(), subtotal);
            if (!couponRes.valid()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, couponRes.message());
            }
            discount = couponRes.discountAmount();
            order.setCouponCode(couponRes.code());
        }

        BigDecimal taxable = subtotal.subtract(discount).max(BigDecimal.ZERO);
        BigDecimal tax = taxable.multiply(TAX_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = taxable.add(tax).setScale(2, RoundingMode.HALF_UP);

        order.setSubtotal(subtotal.setScale(2, RoundingMode.HALF_UP));
        order.setDiscountAmount(discount);
        order.setTaxAmount(tax);
        order.setTotalAmount(total);

        SalesTransaction tx = new SalesTransaction();
        tx.setTransactionRef("TXN-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase());
        tx.setOrder(order);
        tx.setPaymentMethod(req.paymentMethod());
        tx.setPaymentStatus(PaymentStatus.SUCCESS);
        tx.setAmount(total);
        tx.setPaidAt(LocalDateTime.now());
        order.setTransaction(tx);

        Order saved = orderRepository.save(order);
        return toDto(saved);
    }

    public List<OrderDto> listMyOrders(User customer) {
        return orderRepository.findByCustomerIdOrderByOrderedAtDesc(customer.getId())
            .stream().map(this::toDto).toList();
    }

    public List<OrderDto> listAllOrders() {
        return orderRepository.findAllByOrderByOrderedAtDesc()
            .stream().map(this::toDto).toList();
    }

    @Transactional
    public OrderDto updateOrderStatus(Long orderId, OrderStatus status) {
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));

        order.setStatus(status);
        if (status == OrderStatus.DELIVERED && order.getDeliveredAt() == null) {
            order.setDeliveredAt(LocalDateTime.now());
        }
        if (status == OrderStatus.CANCELLED && order.getTransaction() != null) {
            order.getTransaction().setPaymentStatus(PaymentStatus.REFUNDED);
        }
        return toDto(orderRepository.save(order));
    }

    private OrderDto toDto(Order o) {
        List<OrderItemDto> itemDtos = o.getItems().stream()
            .map(i -> new OrderItemDto(
                i.getId(),
                i.getProduct().getId(),
                i.getProduct().getSku(),
                i.getProduct().getName(),
                i.getProduct().getImageUrl(),
                i.getQuantity(),
                i.getUnitPrice(),
                i.getLineTotal()
            ))
            .toList();

        SalesTransaction tx = o.getTransaction();
        return new OrderDto(
            o.getId(),
            o.getOrderNumber(),
            o.getCustomer().getId(),
            o.getCustomer().getFullName(),
            o.getCustomer().getEmail(),
            o.getRegion(),
            o.getShippingAddress(),
            o.getShippingCity(),
            o.getStatus(),
            o.getSubtotal(),
            o.getDiscountAmount(),
            o.getTaxAmount(),
            o.getTotalAmount(),
            o.getCouponCode(),
            tx != null ? tx.getTransactionRef() : null,
            tx != null ? tx.getPaymentMethod().name() : null,
            tx != null ? tx.getPaymentStatus().name() : null,
            o.getOrderedAt(),
            o.getDeliveredAt(),
            itemDtos
        );
    }
}
