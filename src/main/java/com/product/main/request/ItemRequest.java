package com.product.main.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * Request DTO for creating or updating an Item.
 */
@Data
public class ItemRequest {

    @NotNull(message = "Quantity must not be null")
    @Min(value = 0, message = "Quantity must be zero or greater")
    private Integer quantity;
}
