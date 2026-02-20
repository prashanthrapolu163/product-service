package com.product.main.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.product.main.entity.Item;

/**
 * Spring Data JPA repository for Item entities.
 */
@Repository
public interface ItemRepository extends JpaRepository<Item, Long> {
	/**
     * Find all items for a given product with pagination support.
     */
    Page<Item> findByProductProductId(Long productId, Pageable pageable);
}
