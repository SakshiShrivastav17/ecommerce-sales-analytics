package com.novacart.service;

import com.novacart.domain.entity.User;
import com.novacart.domain.enums.Region;
import com.novacart.domain.enums.UserRole;
import com.novacart.dto.AuthDtos.*;
import com.novacart.exception.ApiException;
import com.novacart.repository.UserRepository;
import com.novacart.security.JwtTokenProvider;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        AuthenticationManager authenticationManager,
        JwtTokenProvider jwtTokenProvider
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (userRepository.existsByEmailIgnoreCase(req.email())) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        String validatedRegion = normalizeRegion(req.region());

        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(req.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(UserRole.CUSTOMER);
        user.setRegion(validatedRegion);
        user.setCity(req.city().trim());

        User saved = userRepository.save(user);
        String token = jwtTokenProvider.generateToken(saved.getEmail(), saved.getRole().name());
        return new AuthResponse(token, toSummary(saved));
    }

    public AuthResponse login(LoginRequest req) {
        authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(req.email().trim().toLowerCase(), req.password())
        );
        User user = getByEmail(req.email());
        String token = jwtTokenProvider.generateToken(user.getEmail(), user.getRole().name());
        return new AuthResponse(token, toSummary(user));
    }

    public User getByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email.trim())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }

    public UserSummary toSummary(User user) {
        return new UserSummary(
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getRole().name(),
            user.getRegion(),
            user.getCity()
        );
    }

    public static String normalizeRegion(String regionInput) {
        for (Region r : Region.values()) {
            if (r.name().equalsIgnoreCase(regionInput.trim())) {
                return r.name();
            }
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid region. Must be North, South, East, West, or Central");
    }
}
