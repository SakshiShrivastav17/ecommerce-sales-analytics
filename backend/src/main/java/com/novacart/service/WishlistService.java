package com.novacart.service;

import com.novacart.domain.entity.Product;
import com.novacart.domain.entity.User;
import com.novacart.domain.entity.Wishlist;
import com.novacart.dto.ProductDtos.ProductDto;
import com.novacart.exception.ApiException;
import com.novacart.repository.ProductRepository;
import com.novacart.repository.WishlistRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final ProductRepository productRepository;
    private final ProductService productService;

    public WishlistService(
        WishlistRepository wishlistRepository,
        ProductRepository productRepository,
        ProductService productService
    ) {
        this.wishlistRepository = wishlistRepository;
        this.productRepository = productRepository;
        this.productService = productService;
    }

    public List<ProductDto> listWishlist(User customer) {
        return wishlistRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId())
            .stream()
            .map(w -> productService.getProduct(w.getProduct().getId()))
            .toList();
    }

    @Transactional
    public Map<String, Object> toggleWishlist(User customer, Long productId) {
        var existing = wishlistRepository.findByCustomerIdAndProductId(customer.getId(), productId);
        if (existing.isPresent()) {
            wishlistRepository.delete(existing.get());
            return Map.of("wishlisted", false, "productId", productId);
        }
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found"));
        Wishlist w = new Wishlist();
        w.setCustomer(customer);
        w.setProduct(product);
        wishlistRepository.save(w);
        return Map.of("wishlisted", true, "productId", productId);
    }
}
