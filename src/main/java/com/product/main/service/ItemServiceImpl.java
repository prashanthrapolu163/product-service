package com.product.main.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.product.main.entity.Item;
import com.product.main.entity.Product;
import com.product.main.exception.ResourceNotFoundException;
import com.product.main.repository.ItemRepository;
import com.product.main.repository.ProductRepository;
import com.product.main.request.ItemRequest;
import com.product.main.response.ItemResponse;
import com.product.main.response.PagedResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Implementation of ItemService.
 * Validates that items belong to the specified product before mutating.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ItemServiceImpl implements ItemService {

    private final ItemRepository itemRepository;
    private final ProductRepository productRepository;

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ItemResponse> getItemsByProduct(Long productId, Pageable pageable) {
        verifyProductExists(productId);
        Page<ItemResponse> page = itemRepository
                .findByProductProductId(productId, pageable)
                .map(this::toResponse);
        return PagedResponse.from(page);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public ItemResponse addItem(Long productId, ItemRequest request) {
        Product product = findProductOrThrow(productId);
        Item item = Item.builder()
                .product(product)
                .quantity(request.getQuantity())
                .build();
        Item saved = itemRepository.save(item);
        log.info("Added item id={} to product id={}", saved.getItemId(), productId);
        return toResponse(saved);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public ItemResponse updateItem(Long productId, Long itemId, ItemRequest request) {
        verifyProductExists(productId);
        Item item = findItemOrThrow(itemId, productId);
        item.setQuantity(request.getQuantity());
        Item saved = itemRepository.save(item);
        log.info("Updated item id={} on product id={}", itemId, productId);
        return toResponse(saved);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public void deleteItem(Long productId, Long itemId) {
        verifyProductExists(productId);
        Item item = findItemOrThrow(itemId, productId);
        itemRepository.delete(item);
        log.info("Deleted item id={} from product id={}", itemId, productId);
    }

    // ----------------------------------------------------------------
    // Helpers
    // ----------------------------------------------------------------

    private Product findProductOrThrow(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));
    }

    private void verifyProductExists(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product", "id", productId);
        }
    }

    private Item findItemOrThrow(Long itemId, Long productId) {
        return itemRepository.findById(itemId)
                .filter(i -> i.getProduct().getProductId().equals(productId))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Item", "id", itemId + " for product " + productId));
    }

    private ItemResponse toResponse(Item item) {
        return ItemResponse.builder()
                .itemId(item.getItemId())
                .productId(item.getProduct().getProductId())
                .quantity(item.getQuantity())
                .build();
    }
}
