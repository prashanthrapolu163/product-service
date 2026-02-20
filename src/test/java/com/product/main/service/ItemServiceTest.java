package com.product.main.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.product.main.entity.Item;
import com.product.main.entity.Product;
import com.product.main.exception.ResourceNotFoundException;
import com.product.main.repository.ItemRepository;
import com.product.main.repository.ProductRepository;
import com.product.main.request.ItemRequest;
import com.product.main.response.ItemResponse;
import com.product.main.response.PagedResponse;

/**
 * Unit tests for ItemServiceImpl using Mockito.
 */
@ExtendWith(MockitoExtension.class)
class ItemServiceTest {

    @Mock
    private ItemRepository itemRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ItemServiceImpl itemService;

    private Product sampleProduct;
    private Item sampleItem;

    @BeforeEach
    void setUp() {
        sampleProduct = Product.builder()
                .productId(1L)
                .productName("Widget")
                .createdBy("admin")
                .createdOn(LocalDateTime.now())
                .build();

        sampleItem = Item.builder()
                .itemId(10L)
                .product(sampleProduct)
                .quantity(5)
                .build();
    }

    // ----------------------------------------------------------------
    // getItemsByProduct
    // ----------------------------------------------------------------

    @Test
    @DisplayName("getItemsByProduct – returns paginated items for valid product")
    void getItemsByProduct_validProduct_returnsPaged() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Item> page = new PageImpl<>(List.of(sampleItem), pageable, 1);

        when(productRepository.existsById(1L)).thenReturn(true);
        when(itemRepository.findByProductProductId(1L, pageable)).thenReturn(page);

        PagedResponse<ItemResponse> result = itemService.getItemsByProduct(1L, pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getQuantity()).isEqualTo(5);
    }

    @Test
    @DisplayName("getItemsByProduct – throws when product not found")
    void getItemsByProduct_productNotFound_throws() {
        when(productRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() ->
                itemService.getItemsByProduct(99L, PageRequest.of(0, 10)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ----------------------------------------------------------------
    // addItem
    // ----------------------------------------------------------------

    @Test
    @DisplayName("addItem – creates and returns item linked to product")
    void addItem_validRequest_returnsCreated() {
        ItemRequest request = new ItemRequest();
        request.setQuantity(3);

        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));
        when(itemRepository.save(any(Item.class))).thenReturn(
                Item.builder().itemId(20L).product(sampleProduct).quantity(3).build());

        ItemResponse response = itemService.addItem(1L, request);

        assertThat(response.getQuantity()).isEqualTo(3);
        assertThat(response.getProductId()).isEqualTo(1L);
    }

    // ----------------------------------------------------------------
    // updateItem
    // ----------------------------------------------------------------

    @Test
    @DisplayName("updateItem – updates quantity on existing item")
    void updateItem_validRequest_updatesQuantity() {
        ItemRequest request = new ItemRequest();
        request.setQuantity(99);

        when(productRepository.existsById(1L)).thenReturn(true);
        when(itemRepository.findById(10L)).thenReturn(Optional.of(sampleItem));
        when(itemRepository.save(any(Item.class))).thenAnswer(inv -> inv.getArgument(0));

        ItemResponse response = itemService.updateItem(1L, 10L, request);

        assertThat(response.getQuantity()).isEqualTo(99);
    }

    @Test
    @DisplayName("updateItem – throws when item does not belong to product")
    void updateItem_itemWrongProduct_throws() {
        Item wrongItem = Item.builder()
                .itemId(10L)
                .product(Product.builder().productId(999L).productName("Other").createdBy("x")
                        .createdOn(LocalDateTime.now()).build())
                .quantity(1)
                .build();

        when(productRepository.existsById(1L)).thenReturn(true);
        when(itemRepository.findById(10L)).thenReturn(Optional.of(wrongItem));

        ItemRequest request = new ItemRequest();
        request.setQuantity(5);

        assertThatThrownBy(() -> itemService.updateItem(1L, 10L, request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ----------------------------------------------------------------
    // deleteItem
    // ----------------------------------------------------------------

    @Test
    @DisplayName("deleteItem – deletes item when it belongs to product")
    void deleteItem_valid_callsDelete() {
        when(productRepository.existsById(1L)).thenReturn(true);
        when(itemRepository.findById(10L)).thenReturn(Optional.of(sampleItem));
        doNothing().when(itemRepository).delete(sampleItem);

        itemService.deleteItem(1L, 10L);

        verify(itemRepository).delete(sampleItem);
    }
}
