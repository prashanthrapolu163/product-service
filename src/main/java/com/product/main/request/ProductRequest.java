package com.product.main.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Request DTO for creating or updating a Product.
 * Validated via Jakarta Validation annotations.
 */
@Data
public class ProductRequest {
	@NotBlank(message = "Product name must not be blank")
    @Size(min = 1, max = 255, message = "Product name must be between 1 and 255 characters")
    private String productName;
}
