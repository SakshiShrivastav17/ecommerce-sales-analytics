package com.novacart.controller;

import com.novacart.domain.entity.User;
import com.novacart.dto.ProductDtos.*;
import com.novacart.service.AuthService;
import com.novacart.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api")
public class ProductController {

    private final ProductService productService;
    private final AuthService authService;

    public ProductController(ProductService productService, AuthService authService) {
        this.productService = productService;
        this.authService = authService;
    }

    @GetMapping("/categories")
    public List<CategoryDto> listCategories() {
        return productService.listCategories();
    }

    @GetMapping("/products")
    public List<ProductDto> listProducts(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) BigDecimal minPrice,
        @RequestParam(required = false) BigDecimal maxPrice,
        @RequestParam(required = false) String sort,
        @RequestParam(defaultValue = "false") boolean includeInactive
    ) {
        return productService.listProducts(search, category, minPrice, maxPrice, sort, includeInactive);
    }

    @GetMapping("/products/{id}")
    public ProductDto getProduct(@PathVariable Long id) {
        return productService.getProduct(id);
    }

    @PostMapping("/products")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductDto> createProduct(@Valid @RequestBody ProductSaveRequest req) {
        return ResponseEntity.ok(productService.createProduct(req));
    }

    @PutMapping("/products/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductDto> updateProduct(@PathVariable Long id, @Valid @RequestBody ProductSaveRequest req) {
        return ResponseEntity.ok(productService.updateProduct(id, req));
    }

    @PostMapping("/products/{id}/reviews")
    public ResponseEntity<ReviewDto> addReview(
        @PathVariable Long id,
        @Valid @RequestBody ReviewCreateRequest req,
        Authentication authentication
    ) {
        User customer = authService.getByEmail(authentication.getName());
        return ResponseEntity.ok(productService.addOrUpdateReview(id, customer, req));
    }
}
