package com.product.main.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.product.main.entity.Product;

/**
 * Spring Data JPA repository for Product entities.
 * Provides CRUD operations and paginated search.
 */
@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
	/**
     * Find all products with pagination support.
     */
    Page<Product> findAll(Pageable pageable);

    /**
     * Search products by name (case-insensitive, partial match).
     */
    Page<Product> findByProductNameContainingIgnoreCase(String name, Pageable pageable);

    /**
     * Find a product by its exact name.
     */
    Optional<Product> findByProductName(String productName);
}
