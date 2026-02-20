package com.product.main.service;

import org.springframework.data.domain.Pageable;

import com.product.main.request.ItemRequest;
import com.product.main.response.ItemResponse;
import com.product.main.response.PagedResponse;

/**
 * Service interface for item operations.
 */
public interface ItemService {

    /**
     * Retrieve all items for a given product with pagination.
     *
     * @param productId the product ID
     * @param pageable  pagination configuration
     * @return paginated list of items
     */
    PagedResponse<ItemResponse> getItemsByProduct(Long productId, Pageable pageable);

    /**
     * Add a new item to a product.
     *
     * @param productId the product ID
     * @param request   item data
     * @return the created item
     */
    ItemResponse addItem(Long productId, ItemRequest request);

    /**
     * Update an existing item's quantity.
     *
     * @param productId the product ID
     * @param itemId    the item ID
     * @param request   updated item data
     * @return the updated item
     */
    ItemResponse updateItem(Long productId, Long itemId, ItemRequest request);

    /**
     * Delete an item from a product.
     *
     * @param productId the product ID
     * @param itemId    the item ID
     */
    void deleteItem(Long productId, Long itemId);
}
