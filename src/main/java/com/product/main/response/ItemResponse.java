package com.product.main.response;

import lombok.Builder;
import lombok.Data;

/**
 * Response DTO for Item data returned to clients.
 */
@Data
@Builder
public class ItemResponse {

    private Long itemId;
    private Long productId;
    private Integer quantity;
}
