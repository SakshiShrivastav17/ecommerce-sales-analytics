package com.novacart.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
        @NotBlank @Size(min = 2, max = 120) String fullName,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 6, max = 100) String password,
        @NotBlank String region,
        @NotBlank @Size(min = 2, max = 80) String city
    ) {}

    public record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password
    ) {}

    public record UserSummary(
        Long id,
        String fullName,
        String email,
        String role,
        String region,
        String city
    ) {}

    public record AuthResponse(
        String token,
        UserSummary user
    ) {}
}
