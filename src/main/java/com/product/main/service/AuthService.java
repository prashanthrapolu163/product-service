package com.product.main.service;

import com.product.main.request.LoginRequest;
import com.product.main.request.RefreshTokenRequest;
import com.product.main.request.RegisterRequest;
import com.product.main.response.AuthResponse;

/**
 * Service interface for authentication operations.
 */
public interface AuthService {

    /**
     * Register a new user and return an auth token pair.
     *
     * @param request registration details
     * @return JWT access + refresh token pair
     */
    AuthResponse register(RegisterRequest request);

    /**
     * Authenticate a user and return a token pair.
     *
     * @param request login credentials
     * @return JWT access + refresh token pair
     */
    AuthResponse login(LoginRequest request);

    /**
     * Rotate a refresh token and return a new token pair.
     *
     * @param request the current refresh token
     * @return new JWT access + refresh token pair
     */
    AuthResponse refreshToken(RefreshTokenRequest request);

    /**
     * Invalidate the refresh token for the given username (logout).
     *
     * @param username the authenticated user's username
     */
    void logout(String username);
}
