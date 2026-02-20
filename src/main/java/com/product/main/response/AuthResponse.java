package com.product.main.response;

import java.util.List;

import lombok.Builder;
import lombok.Data;

/**
 * Response DTO returned on successful authentication or token refresh.
 */
@Data
@Builder
public class AuthResponse {

    private String accessToken;
    private String refreshToken;
    @Builder.Default
    private String tokenType = "Bearer";
    private String userName;
    private List<String> roles;
}
