package com.product.main.service;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.product.main.entity.RefreshToken;
import com.product.main.entity.Role;
import com.product.main.entity.User;
import com.product.main.exception.DuplicateResourceException;
import com.product.main.exception.ResourceNotFoundException;
import com.product.main.exception.TokenException;
import com.product.main.repository.RefreshTokenRepository;
import com.product.main.repository.RoleRepository;
import com.product.main.repository.UserRepository;
import com.product.main.request.LoginRequest;
import com.product.main.request.RefreshTokenRequest;
import com.product.main.request.RegisterRequest;
import com.product.main.response.AuthResponse;
import com.product.main.security.JwtUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Implementation of AuthService.
 * Handles registration, login, token refresh with rotation, and logout.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;
    private final UserDetailsService userDetailsService;

    @Value("${app.jwt.refresh-expiration-ms}")
    private long refreshTokenDurationMs;

    /**
     * {@inheritDoc}
     * Assigns the default ROLE_USER to every new registration.
     */
    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUserName(request.getUserName())) {
            throw new DuplicateResourceException(
                    "Username '" + request.getUserName() + "' is already taken");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException(
                    "Email '" + request.getEmail() + "' is already in use");
        }
        System.out.println(request);
        Role userRole = roleRepository.findByRoleName("ROLE_USER")
                .orElseThrow(() -> new ResourceNotFoundException("Role", "name", "ROLE_USER"));

        User user = User.builder()
                .userName(request.getUserName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .roles(Set.of(userRole))
                .build();

        userRepository.save(user);
        log.info("Registered new user: {}", user.getUserName());

        return buildAuthResponse(user);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public AuthResponse login(LoginRequest request) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUserName(), request.getPassword()));

        User user = userRepository.findByUserName(request.getUserName())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User", "username", request.getUserName()));

        log.info("User logged in: {}", user.getUserName());
        return buildAuthResponse(user);
    }

    /**
     * {@inheritDoc}
     * Implements refresh token rotation: the old token is deleted, a new one is issued.
     */
    @Override
    @Transactional
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        RefreshToken storedToken = refreshTokenRepository.findByRefreshToken(request.getRefreshToken())
                .orElseThrow(() -> new TokenException(request.getRefreshToken(), "Token not found"));

        if (storedToken.getExpiryDate().isBefore(Instant.now())) {
            refreshTokenRepository.delete(storedToken);
            throw new TokenException(request.getRefreshToken(), "Refresh token has expired");
        }

        // Token rotation: delete old, issue new
        User user = storedToken.getUser();
        refreshTokenRepository.delete(storedToken);

        log.info("Rotated refresh token for user: {}", user.getUserName());
        return buildAuthResponse(user);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public void logout(String username) {
        User user = userRepository.findByUserName(username)
                .orElseThrow(() -> new ResourceNotFoundException("User", "username", username));
        refreshTokenRepository.deleteByUser(user);
        log.info("User logged out: {}", username);
    }

    // ----------------------------------------------------------------
    // Helpers
    // ----------------------------------------------------------------

    /**
     * Build an AuthResponse by generating an access token and a refresh token
     * for the given user.
     */
    private AuthResponse buildAuthResponse(User user) {
        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getUserName());
        String accessToken   = jwtUtils.generateAccessToken(userDetails);
        String refreshToken  = createRefreshToken(user);

        List<String> roles = user.getRoles().stream()
                .map(Role::getRoleName)
                .collect(Collectors.toList());

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .userName(user.getUserName())
                .roles(roles)
                .build();
    }

    /**
     * Persist a new refresh token for the given user.
     * Deletes any existing token first to enforce one-session-per-user.
     */
    private String createRefreshToken(User user) {
        refreshTokenRepository.deleteByUser(user);

        String tokenValue = UUID.randomUUID().toString();
        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .refreshToken(tokenValue)
                .expiryDate(Instant.now().plusMillis(refreshTokenDurationMs))
                .build();

        refreshTokenRepository.save(refreshToken);
        return tokenValue;
    }
}
