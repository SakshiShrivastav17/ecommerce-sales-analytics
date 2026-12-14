package com.novacart.controller;

import com.novacart.domain.entity.User;
import com.novacart.dto.ProductDtos.ProductDto;
import com.novacart.service.AuthService;
import com.novacart.service.WishlistService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/wishlist")
public class WishlistController {

    private final WishlistService wishlistService;
    private final AuthService authService;

    public WishlistController(WishlistService wishlistService, AuthService authService) {
        this.wishlistService = wishlistService;
        this.authService = authService;
    }

    @GetMapping
    public List<ProductDto> list(Authentication authentication) {
        User user = authService.getByEmail(authentication.getName());
        return wishlistService.listWishlist(user);
    }

    @PostMapping("/{productId}/toggle")
    public Map<String, Object> toggle(@PathVariable Long productId, Authentication authentication) {
        User user = authService.getByEmail(authentication.getName());
        return wishlistService.toggleWishlist(user, productId);
    }
}
