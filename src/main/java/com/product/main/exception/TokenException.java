package com.product.main.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when a refresh token is invalid, expired, or not found.
 */
@ResponseStatus(HttpStatus.UNAUTHORIZED)
public class TokenException extends RuntimeException {

    public TokenException(String token, String message) {
        super(String.format("Failed for token [%s]: %s", token, message));
    }
}
