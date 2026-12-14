package com.novacart.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class ProductDtos {
    private ProductDtos() {}

    public record CategoryDto(
        Long id,
        String name,
        String slug,
        String description
    ) {}

    public record ReviewDto(
        Long id,
        Long productId,
        String customerName,
        Integer rating,
        String comment,
        LocalDateTime createdAt
    ) {}

    public record ReviewCreateRequest(
        @NotNull @Min(1) @Max(5) Integer rating,
        @NotBlank @Size(min = 3, max = 1200) String comment
    ) {}

    public record ProductDto(
        Long id,
        String sku,
        String name,
        String slug,
        Long categoryId,
        String categoryName,
        String categorySlug,
        String description,
        BigDecimal unitPrice,
        BigDecimal costPrice,
        Integer stockQuantity,
        String imageUrl,
        Boolean featured,
        Boolean active,
        Double averageRating,
        Integer reviewCount,
        Integer unitsSold,
        List<ReviewDto> reviews
    ) {}

    public record ProductSaveRequest(
        @NotBlank @Size(max = 40) String sku,
        @NotBlank @Size(max = 160) String name,
        @NotNull Long categoryId,
        @NotBlank @Size(max = 2000) String description,
        @NotNull @DecimalMin("0.01") BigDecimal unitPrice,
        @NotNull @DecimalMin("0.00") BigDecimal costPrice,
        @NotNull @Min(0) Integer stockQuantity,
        @NotBlank @Size(max = 500) String imageUrl,
        Boolean featured,
        Boolean active
    ) {}
}
