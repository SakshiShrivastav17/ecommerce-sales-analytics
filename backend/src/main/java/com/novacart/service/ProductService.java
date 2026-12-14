package com.novacart.service;

import com.novacart.domain.entity.Category;
import com.novacart.domain.entity.Product;
import com.novacart.domain.entity.Review;
import com.novacart.domain.entity.User;
import com.novacart.dto.ProductDtos.*;
import com.novacart.exception.ApiException;
import com.novacart.repository.CategoryRepository;
import com.novacart.repository.ProductRepository;
import com.novacart.repository.ReviewRepository;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ReviewRepository reviewRepository;
    private final JdbcTemplate jdbcTemplate;

    public ProductService(
        ProductRepository productRepository,
        CategoryRepository categoryRepository,
        ReviewRepository reviewRepository,
        JdbcTemplate jdbcTemplate
    ) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.reviewRepository = reviewRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<CategoryDto> listCategories() {
        return categoryRepository.findAll().stream()
            .map(c -> new CategoryDto(c.getId(), c.getName(), c.getSlug(), c.getDescription()))
            .toList();
    }

    public List<ProductDto> listProducts(
        String search,
        String categorySlug,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        String sortBy,
        boolean includeInactive
    ) {
        List<Product> base = includeInactive
            ? productRepository.findAllByOrderByCreatedAtDesc()
            : productRepository.findByActiveTrueOrderByFeaturedDescCreatedAtDesc();

        Map<Long, Integer> unitsSoldMap = fetchUnitsSoldMap();

        List<ProductDto> filtered = base.stream()
            .filter(p -> categorySlug == null || categorySlug.isBlank()
                || p.getCategory().getSlug().equalsIgnoreCase(categorySlug.trim()))
            .filter(p -> minPrice == null || p.getUnitPrice().compareTo(minPrice) >= 0)
            .filter(p -> maxPrice == null || p.getUnitPrice().compareTo(maxPrice) <= 0)
            .filter(p -> {
                if (search == null || search.isBlank()) return true;
                String q = search.trim().toLowerCase();
                return p.getName().toLowerCase().contains(q)
                    || p.getDescription().toLowerCase().contains(q)
                    || p.getSku().toLowerCase().contains(q)
                    || p.getCategory().getName().toLowerCase().contains(q);
            })
            .map(p -> toDto(p, unitsSoldMap.getOrDefault(p.getId(), 0), false))
            .toList();

        List<ProductDto> mutable = new ArrayList<>(filtered);
        if ("price_asc".equalsIgnoreCase(sortBy)) {
            mutable.sort(Comparator.comparing(ProductDto::unitPrice));
        } else if ("price_desc".equalsIgnoreCase(sortBy)) {
            mutable.sort(Comparator.comparing(ProductDto::unitPrice).reversed());
        } else if ("best_selling".equalsIgnoreCase(sortBy)) {
            mutable.sort(Comparator.comparing(ProductDto::unitsSold).reversed());
        } else if ("rating".equalsIgnoreCase(sortBy)) {
            mutable.sort(Comparator.comparing(ProductDto::averageRating).reversed());
        }
        return mutable;
    }

    public ProductDto getProduct(Long id) {
        Product p = productRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found"));
        int sold = fetchUnitsSoldMap().getOrDefault(p.getId(), 0);
        return toDto(p, sold, true);
    }

    @Transactional
    public ProductDto createProduct(ProductSaveRequest req) {
        if (productRepository.findBySkuIgnoreCase(req.sku().trim()).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "SKU already exists: " + req.sku());
        }
        Category category = categoryRepository.findById(req.categoryId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Category not found"));

        Product product = new Product();
        applyFields(product, req, category);
        product.setSlug(generateUniqueSlug(req.name()));
        Product saved = productRepository.save(product);
        return toDto(saved, 0, false);
    }

    @Transactional
    public ProductDto updateProduct(Long id, ProductSaveRequest req) {
        Product product = productRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found"));
        Category category = categoryRepository.findById(req.categoryId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Category not found"));

        applyFields(product, req, category);
        Product saved = productRepository.save(product);
        int sold = fetchUnitsSoldMap().getOrDefault(saved.getId(), 0);
        return toDto(saved, sold, false);
    }

    @Transactional
    public ReviewDto addOrUpdateReview(Long productId, User customer, ReviewCreateRequest req) {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found"));

        Review review = reviewRepository.findByProductIdAndCustomerId(productId, customer.getId())
            .orElseGet(Review::new);
        review.setProduct(product);
        review.setCustomer(customer);
        review.setRating(req.rating());
        review.setComment(req.comment().trim());
        Review saved = reviewRepository.save(review);

        return new ReviewDto(
            saved.getId(),
            productId,
            customer.getFullName(),
            saved.getRating(),
            saved.getComment(),
            saved.getCreatedAt()
        );
    }

    private void applyFields(Product product, ProductSaveRequest req, Category category) {
        product.setSku(req.sku().trim().toUpperCase());
        product.setName(req.name().trim());
        product.setCategory(category);
        product.setDescription(req.description().trim());
        product.setUnitPrice(req.unitPrice());
        product.setCostPrice(req.costPrice());
        product.setStockQuantity(req.stockQuantity());
        product.setImageUrl(req.imageUrl().trim());
        product.setFeatured(Boolean.TRUE.equals(req.featured()));
        product.setActive(req.active() == null || req.active());
    }

    private String generateUniqueSlug(String name) {
        String base = name.toLowerCase()
            .replaceAll("[^a-z0-9]+", "-")
            .replaceAll("(^-|-$)", "");
        return base + "-" + (System.currentTimeMillis() % 100000);
    }

    private Map<Long, Integer> fetchUnitsSoldMap() {
        String sql = """
            SELECT oi.product_id, COALESCE(SUM(oi.quantity), 0) AS sold
            FROM order_items oi
            JOIN orders o ON o.id = oi.order_id
            WHERE o.status <> 'CANCELLED'
            GROUP BY oi.product_id
            """;
        Map<Long, Integer> map = new HashMap<>();
        jdbcTemplate.query(sql, rs -> {
            map.put(rs.getLong("product_id"), rs.getInt("sold"));
        });
        return map;
    }

    private ProductDto toDto(Product p, int unitsSold, boolean includeReviews) {
        List<Review> reviews = reviewRepository.findByProductIdOrderByCreatedAtDesc(p.getId());
        double avgRating = reviews.isEmpty()
            ? 4.7
            : Math.round(reviews.stream().mapToInt(Review::getRating).average().orElse(0.0) * 10.0) / 10.0;

        List<ReviewDto> reviewDtos = includeReviews
            ? reviews.stream().map(r -> new ReviewDto(
                r.getId(), p.getId(), r.getCustomer().getFullName(),
                r.getRating(), r.getComment(), r.getCreatedAt()
            )).toList()
            : List.of();

        return new ProductDto(
            p.getId(),
            p.getSku(),
            p.getName(),
            p.getSlug(),
            p.getCategory().getId(),
            p.getCategory().getName(),
            p.getCategory().getSlug(),
            p.getDescription(),
            p.getUnitPrice(),
            p.getCostPrice(),
            p.getStockQuantity(),
            p.getImageUrl(),
            p.getFeatured(),
            p.getActive(),
            avgRating,
            reviews.size(),
            unitsSold,
            reviewDtos
        );
    }
}
