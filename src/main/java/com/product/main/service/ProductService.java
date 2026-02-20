package com.product.main.service;

import org.springframework.data.domain.Pageable;

import com.product.main.request.ProductRequest;
import com.product.main.response.PagedResponse;
import com.product.main.response.ProductResponse;

/**
 * Service interface defining the business operations for Products.
 */
public interface ProductService {

    /**
     * Retrieve all products with pagination.
     *
     * @param pageable pagination configuration
     * @param search   optional name filter (null or empty = return all)
     * @return paginated list of product responses
     */
    PagedResponse<ProductResponse> getAllProducts(Pageable pageable, String search);

    /**
     * Retrieve a single product by ID.
     *
     * @param id the product ID
     * @return the matching product
     */
    ProductResponse getProductById(Long id);

    /**
     * Create a new product.
     *
     * @param request     the product data
     * @param createdBy   the username of the creator
     * @return the created product response
     */
    ProductResponse createProduct(ProductRequest request, String createdBy);

    /**
     * Update an existing product.
     *
     * @param id          the product ID
     * @param request     the updated data
     * @param modifiedBy  the username of the modifier
     * @return the updated product response
     */
    ProductResponse updateProduct(Long id, ProductRequest request, String modifiedBy);

    /**
     * Delete a product and all of its items.
     *
     * @param id the product ID
     */
    void deleteProduct(Long id);
}
