package com.product.main.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.product.main.entity.Product;
import com.product.main.exception.ResourceNotFoundException;
import com.product.main.repository.ProductRepository;
import com.product.main.request.ProductRequest;
import com.product.main.response.PagedResponse;
import com.product.main.response.ProductResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Implementation of ProductService.
 * Handles all business logic for product CRUD operations.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;

    /**
     * {@inheritDoc}
     * Supports optional name search with pagination.
     */
    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ProductResponse> getAllProducts(Pageable pageable, String search) {
        Page<Product> productPage;

        if (StringUtils.hasText(search)) {
            productPage = productRepository.findByProductNameContainingIgnoreCase(search, pageable);
        } else {
            productPage = productRepository.findAll(pageable);
        }

        Page<ProductResponse> responsePage = productPage.map(this::toResponse);
        return PagedResponse.from(responsePage);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        Product product = findProductOrThrow(id);
        return toResponse(product);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public ProductResponse createProduct(ProductRequest request, String createdBy) {
        Product product = Product.builder()
                .productName(request.getProductName())
                .createdBy(createdBy)
                .build();

        Product saved = productRepository.save(product);
        log.info("Created product with id={} by {}", saved.getProductId(), createdBy);
        return toResponse(saved);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request, String modifiedBy) {
        Product product = findProductOrThrow(id);
        product.setProductName(request.getProductName());
        product.setModifiedBy(modifiedBy);

        Product saved = productRepository.save(product);
        log.info("Updated product id={} by {}", id, modifiedBy);
        return toResponse(saved);
    }

    /**
     * {@inheritDoc}
     * Cascades deletion to all associated items.
     */
    @Override
    @Transactional
    public void deleteProduct(Long id) {
        Product product = findProductOrThrow(id);
        productRepository.delete(product);
        log.info("Deleted product id={}", id);
    }

    // ----------------------------------------------------------------
    // Helpers
    // ----------------------------------------------------------------

    private Product findProductOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));
    }

    private ProductResponse toResponse(Product product) {
        return ProductResponse.builder()
                .productId(product.getProductId())
                .productName(product.getProductName())
                .createdBy(product.getCreatedBy())
                .createdOn(product.getCreatedOn())
                .modifiedBy(product.getModifiedBy())
                .modifiedOn(product.getModifiedOn())
                .build();
    }
}
