package com.product.main.response;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Data;

/**
 * Response DTO for Product data returned to clients.
 */
@Data
@Builder
public class ProductResponse {

    private Long productId;
    private String productName;
    private String createdBy;
    private LocalDateTime createdOn;
    private String modifiedBy;
    private LocalDateTime modifiedOn;
}
