package com.novacart.service;

import com.novacart.domain.entity.*;
import com.novacart.domain.enums.OrderStatus;
import com.novacart.domain.enums.PaymentMethod;
import com.novacart.domain.enums.PaymentStatus;
import com.novacart.domain.enums.UserRole;
import com.novacart.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final ReviewRepository reviewRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(
        UserRepository userRepository,
        ProductRepository productRepository,
        OrderRepository orderRepository,
        ReviewRepository reviewRepository,
        PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.reviewRepository = reviewRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        User admin = createUser("Sakshi Shrivastav", "admin@novacart.dev", UserRole.ADMIN, "West", "Mumbai");

        User ananya = createUser("Ananya Sharma", "ananya@novacart.dev", UserRole.CUSTOMER, "North", "New Delhi");
        User rohan = createUser("Rohan Verma", "rohan@novacart.dev", UserRole.CUSTOMER, "South", "Bengaluru");
        User meera = createUser("Meera Iyer", "meera@novacart.dev", UserRole.CUSTOMER, "West", "Pune");
        User kabir = createUser("Kabir Malhotra", "kabir@novacart.dev", UserRole.CUSTOMER, "North", "Gurugram");
        User diya = createUser("Diya Chatterjee", "diya@novacart.dev", UserRole.CUSTOMER, "East", "Kolkata");
        User arjun = createUser("Arjun Reddy", "arjun@novacart.dev", UserRole.CUSTOMER, "South", "Hyderabad");
        User sneha = createUser("Sneha Joshi", "sneha@novacart.dev", UserRole.CUSTOMER, "Central", "Indore");
        User vikram = createUser("Vikram Patel", "vikram@novacart.dev", UserRole.CUSTOMER, "West", "Ahmedabad");
        User nisha = createUser("Nisha Nair", "nisha@novacart.dev", UserRole.CUSTOMER, "South", "Kochi");
        User dev = createUser("Dev Kapoor", "dev@novacart.dev", UserRole.CUSTOMER, "East", "Bhubaneswar");
        User tara = createUser("Tara Kulkarni", "tara@novacart.dev", UserRole.CUSTOMER, "Central", "Bhopal");

        Map<String, Product> skuMap = productRepository.findAll().stream()
            .collect(Collectors.toMap(Product::getSku, Function.identity()));

        LocalDateTime now = LocalDateTime.now();

        // Month -5 (oldest): Build steady historical sales curve
        seedOrder("ORD-2607-001", ananya, "West", "42 Marine Drive", "Mumbai", OrderStatus.DELIVERED,
            PaymentMethod.CARD, now.minusMonths(5).minusDays(12), "WELCOME10", 10,
            List.of(itemSpec(skuMap.get("NC-EL-101"), 1), itemSpec(skuMap.get("NC-AC-501"), 1)));
        seedOrder("ORD-2607-002", rohan, "South", "18 Indiranagar 100ft Rd", "Bengaluru", OrderStatus.DELIVERED,
            PaymentMethod.UPI, now.minusMonths(5).minusDays(6), null, 0,
            List.of(itemSpec(skuMap.get("NC-EL-102"), 1), itemSpec(skuMap.get("NC-HL-301"), 1)));
        seedOrder("ORD-2607-003", kabir, "North", "77 DLF Phase 4", "Gurugram", OrderStatus.DELIVERED,
            PaymentMethod.CARD, now.minusMonths(5).minusDays(2), null, 0,
            List.of(itemSpec(skuMap.get("NC-EL-103"), 1)));

        // Month -4
        seedOrder("ORD-2608-004", ananya, "North", "14 Connaught Place", "New Delhi", OrderStatus.DELIVERED,
            PaymentMethod.UPI, now.minusMonths(4).minusDays(18), null, 0,
            List.of(itemSpec(skuMap.get("NC-FA-202"), 1), itemSpec(skuMap.get("NC-AC-502"), 2)));
        seedOrder("ORD-2608-005", meera, "West", "9 Koregaon Park", "Pune", OrderStatus.DELIVERED,
            PaymentMethod.NET_BANKING, now.minusMonths(4).minusDays(10), null, 0,
            List.of(itemSpec(skuMap.get("NC-FG-401"), 1), itemSpec(skuMap.get("NC-FG-402"), 2)));
        seedOrder("ORD-2608-006", diya, "East", "55 Park Street", "Kolkata", OrderStatus.DELIVERED,
            PaymentMethod.CARD, now.minusMonths(4).minusDays(4), "WELCOME10", 10,
            List.of(itemSpec(skuMap.get("NC-FA-201"), 2), itemSpec(skuMap.get("NC-HL-302"), 1)));
        seedOrder("ORD-2608-007", rohan, "South", "18 Indiranagar 100ft Rd", "Bengaluru", OrderStatus.DELIVERED,
            PaymentMethod.UPI, now.minusMonths(4).minusDays(1), "VIP20", 20,
            List.of(itemSpec(skuMap.get("NC-EL-103"), 1), itemSpec(skuMap.get("NC-AC-503"), 1)));

        // Month -3
        seedOrder("ORD-2609-008", ananya, "North", "14 Connaught Place", "New Delhi", OrderStatus.DELIVERED,
            PaymentMethod.CARD, now.minusMonths(3).minusDays(20), "SAVE15", 15,
            List.of(itemSpec(skuMap.get("NC-EL-103"), 1), itemSpec(skuMap.get("NC-HL-301"), 1)));
        seedOrder("ORD-2609-009", arjun, "South", "33 Jubilee Hills", "Hyderabad", OrderStatus.DELIVERED,
            PaymentMethod.UPI, now.minusMonths(3).minusDays(14), null, 0,
            List.of(itemSpec(skuMap.get("NC-EL-101"), 1), itemSpec(skuMap.get("NC-FG-403"), 1)));
        seedOrder("ORD-2609-010", sneha, "Central", "21 Vijay Nagar", "Indore", OrderStatus.DELIVERED,
            PaymentMethod.WALLET, now.minusMonths(3).minusDays(8), null, 0,
            List.of(itemSpec(skuMap.get("NC-FA-203"), 1), itemSpec(skuMap.get("NC-HL-303"), 1)));
        seedOrder("ORD-2609-011", kabir, "North", "77 DLF Phase 4", "Gurugram", OrderStatus.DELIVERED,
            PaymentMethod.CARD, now.minusMonths(3).minusDays(3), null, 0,
            List.of(itemSpec(skuMap.get("NC-EL-102"), 1), itemSpec(skuMap.get("NC-EL-104"), 1)));
        seedOrder("ORD-2609-012", vikram, "West", "88 SG Highway", "Ahmedabad", OrderStatus.DELIVERED,
            PaymentMethod.NET_BANKING, now.minusMonths(3).minusDays(1), null, 0,
            List.of(itemSpec(skuMap.get("NC-FA-202"), 1)));

        // Month -2
        seedOrder("ORD-2610-013", ananya, "North", "14 Connaught Place", "New Delhi", OrderStatus.DELIVERED,
            PaymentMethod.UPI, now.minusMonths(2).minusDays(19), null, 0,
            List.of(itemSpec(skuMap.get("NC-FG-401"), 1), itemSpec(skuMap.get("NC-AC-501"), 2)));
        seedOrder("ORD-2610-014", rohan, "South", "18 Indiranagar 100ft Rd", "Bengaluru", OrderStatus.DELIVERED,
            PaymentMethod.CARD, now.minusMonths(2).minusDays(14), "SAVE15", 15,
            List.of(itemSpec(skuMap.get("NC-EL-101"), 1), itemSpec(skuMap.get("NC-AC-503"), 1)));
        seedOrder("ORD-2610-015", meera, "West", "9 Koregaon Park", "Pune", OrderStatus.DELIVERED,
            PaymentMethod.CARD, now.minusMonths(2).minusDays(9), null, 0,
            List.of(itemSpec(skuMap.get("NC-EL-103"), 1), itemSpec(skuMap.get("NC-HL-301"), 1)));
        seedOrder("ORD-2610-016", diya, "East", "55 Park Street", "Kolkata", OrderStatus.DELIVERED,
            PaymentMethod.UPI, now.minusMonths(2).minusDays(4), null, 0,
            List.of(itemSpec(skuMap.get("NC-EL-101"), 1), itemSpec(skuMap.get("NC-AC-502"), 1)));
        seedOrder("ORD-2610-017", nisha, "South", "12 Marine Drive", "Kochi", OrderStatus.DELIVERED,
            PaymentMethod.WALLET, now.minusMonths(2).minusDays(2), null, 0,
            List.of(itemSpec(skuMap.get("NC-HL-302"), 1), itemSpec(skuMap.get("NC-FG-402"), 1)));

        // Month -1
        seedOrder("ORD-2611-018", ananya, "North", "14 Connaught Place", "New Delhi", OrderStatus.DELIVERED,
            PaymentMethod.CARD, now.minusMonths(1).minusDays(21), "VIP20", 20,
            List.of(itemSpec(skuMap.get("NC-EL-102"), 1), itemSpec(skuMap.get("NC-FA-202"), 1)));
        seedOrder("ORD-2611-019", rohan, "South", "18 Indiranagar 100ft Rd", "Bengaluru", OrderStatus.DELIVERED,
            PaymentMethod.UPI, now.minusMonths(1).minusDays(15), null, 0,
            List.of(itemSpec(skuMap.get("NC-FG-401"), 1), itemSpec(skuMap.get("NC-FG-403"), 1)));
        seedOrder("ORD-2611-020", kabir, "North", "77 DLF Phase 4", "Gurugram", OrderStatus.DELIVERED,
            PaymentMethod.CARD, now.minusMonths(1).minusDays(11), "VIP20", 20,
            List.of(itemSpec(skuMap.get("NC-EL-101"), 2), itemSpec(skuMap.get("NC-AC-501"), 1)));
        seedOrder("ORD-2611-021", meera, "West", "9 Koregaon Park", "Pune", OrderStatus.DELIVERED,
            PaymentMethod.UPI, now.minusMonths(1).minusDays(7), null, 0,
            List.of(itemSpec(skuMap.get("NC-FA-201"), 2), itemSpec(skuMap.get("NC-FA-203"), 1)));
        seedOrder("ORD-2611-022", arjun, "South", "33 Jubilee Hills", "Hyderabad", OrderStatus.DELIVERED,
            PaymentMethod.NET_BANKING, now.minusMonths(1).minusDays(3), null, 0,
            List.of(itemSpec(skuMap.get("NC-EL-103"), 1)));
        seedOrder("ORD-2611-023", dev, "East", "64 Saheed Nagar", "Bhubaneswar", OrderStatus.DELIVERED,
            PaymentMethod.UPI, now.minusMonths(1).minusDays(1), "WELCOME10", 10,
            List.of(itemSpec(skuMap.get("NC-EL-102"), 1), itemSpec(skuMap.get("NC-AC-502"), 1)));

        // Current Month (active recent orders)
        seedOrder("ORD-2612-024", ananya, "North", "14 Connaught Place", "New Delhi", OrderStatus.DELIVERED,
            PaymentMethod.CARD, now.minusDays(11), null, 0,
            List.of(itemSpec(skuMap.get("NC-EL-101"), 1), itemSpec(skuMap.get("NC-HL-301"), 2)));
        seedOrder("ORD-2612-025", rohan, "South", "18 Indiranagar 100ft Rd", "Bengaluru", OrderStatus.SHIPPED,
            PaymentMethod.UPI, now.minusDays(7), null, 0,
            List.of(itemSpec(skuMap.get("NC-EL-104"), 1), itemSpec(skuMap.get("NC-AC-501"), 2)));
        seedOrder("ORD-2612-026", kabir, "North", "77 DLF Phase 4", "Gurugram", OrderStatus.CONFIRMED,
            PaymentMethod.CARD, now.minusDays(4), "SAVE15", 15,
            List.of(itemSpec(skuMap.get("NC-FA-202"), 1), itemSpec(skuMap.get("NC-FG-401"), 1)));
        seedOrder("ORD-2612-027", sneha, "Central", "21 Vijay Nagar", "Indore", OrderStatus.SHIPPED,
            PaymentMethod.UPI, now.minusDays(2), null, 0,
            List.of(itemSpec(skuMap.get("NC-EL-101"), 1), itemSpec(skuMap.get("NC-HL-302"), 1)));
        seedOrder("ORD-2612-028", tara, "Central", "15 Arera Colony", "Bhopal", OrderStatus.CONFIRMED,
            PaymentMethod.WALLET, now.minusDays(1), "WELCOME10", 10,
            List.of(itemSpec(skuMap.get("NC-FA-201"), 1), itemSpec(skuMap.get("NC-AC-503"), 1)));

        // Product Reviews
        seedReview(skuMap.get("NC-EL-101"), ananya, 5, "Incredible ANC isolation on flights and crisp studio sound.");
        seedReview(skuMap.get("NC-EL-101"), kabir, 5, "45-hour battery easily lasts my whole work week.");
        seedReview(skuMap.get("NC-EL-102"), rohan, 5, "The gasket mount typing feel and aluminum body are unmatched.");
        seedReview(skuMap.get("NC-EL-103"), meera, 5, "Single-cable USB-C charging keeps my desk super clean.");
        seedReview(skuMap.get("NC-FG-401"), rohan, 4, "Accurate dual-band GPS and great 14-day battery life.");
        seedReview(skuMap.get("NC-FA-202"), ananya, 5, "Premium leather finish with plenty of smart compartments.");
        seedReview(skuMap.get("NC-HL-301"), sneha, 5, "Zero screen glare during late-night SQL & coding sessions.");
    }

    private User createUser(String name, String email, UserRole role, String region, String city) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode("Password123!"));
        u.setRole(role);
        u.setRegion(region);
        u.setCity(city);
        return userRepository.save(u);
    }

    private record ItemSpec(Product product, int qty) {}

    private ItemSpec itemSpec(Product p, int qty) {
        return new ItemSpec(p, qty);
    }

    private void seedOrder(
        String orderNumber, User customer, String region, String address, String city,
        OrderStatus status, PaymentMethod method, LocalDateTime orderedAt,
        String couponCode, int discountPct, List<ItemSpec> specs
    ) {
        Order o = new Order();
        o.setOrderNumber(orderNumber);
        o.setCustomer(customer);
        o.setRegion(region);
        o.setShippingAddress(address);
        o.setShippingCity(city);
        o.setStatus(status);
        o.setOrderedAt(orderedAt);
        if (status == OrderStatus.DELIVERED) {
            o.setDeliveredAt(orderedAt.plusDays(3));
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        for (ItemSpec spec : specs) {
            BigDecimal line = spec.product().getUnitPrice().multiply(BigDecimal.valueOf(spec.qty()));
            subtotal = subtotal.add(line);

            OrderItem oi = new OrderItem();
            oi.setOrder(o);
            oi.setProduct(spec.product());
            oi.setQuantity(spec.qty());
            oi.setUnitPrice(spec.product().getUnitPrice());
            oi.setUnitCost(spec.product().getCostPrice());
            oi.setLineTotal(line);
            o.getItems().add(oi);
        }

        BigDecimal discount = discountPct > 0
            ? subtotal.multiply(BigDecimal.valueOf(discountPct)).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
            : BigDecimal.ZERO;
        BigDecimal taxable = subtotal.subtract(discount);
        BigDecimal tax = taxable.multiply(new BigDecimal("0.08")).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = taxable.add(tax).setScale(2, RoundingMode.HALF_UP);

        o.setSubtotal(subtotal.setScale(2, RoundingMode.HALF_UP));
        o.setDiscountAmount(discount);
        o.setTaxAmount(tax);
        o.setTotalAmount(total);
        o.setCouponCode(couponCode);

        SalesTransaction tx = new SalesTransaction();
        tx.setTransactionRef("TXN-" + orderNumber.substring(4));
        tx.setOrder(o);
        tx.setPaymentMethod(method);
        tx.setPaymentStatus(PaymentStatus.SUCCESS);
        tx.setAmount(total);
        tx.setPaidAt(orderedAt);
        o.setTransaction(tx);

        orderRepository.save(o);
    }

    private void seedReview(Product product, User customer, int rating, String comment) {
        Review r = new Review();
        r.setProduct(product);
        r.setCustomer(customer);
        r.setRating(rating);
        r.setComment(comment);
        reviewRepository.save(r);
    }
}
