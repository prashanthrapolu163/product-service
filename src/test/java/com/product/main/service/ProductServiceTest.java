package com.product.main.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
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

import com.product.main.entity.Product;
import com.product.main.exception.ResourceNotFoundException;
import com.product.main.repository.ProductRepository;
import com.product.main.request.ProductRequest;
import com.product.main.response.PagedResponse;
import com.product.main.response.ProductResponse;

/**
 * Unit tests for ProductServiceImpl using Mockito.
 * Verifies business logic without touching the database.
 */
@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductServiceImpl productService;

    private Product sampleProduct;

    @BeforeEach
    void setUp() {
        sampleProduct = Product.builder()
                .productId(1L)
                .productName("Test Widget")
                .createdBy("admin")
                .createdOn(LocalDateTime.now())
                .build();
    }

    // ----------------------------------------------------------------
    // getAllProducts
    // ----------------------------------------------------------------

    @Test
    @DisplayName("getAllProducts – returns paginated results when no search term")
    void getAllProducts_noSearch_returnsPaged() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Product> page = new PageImpl<>(List.of(sampleProduct), pageable, 1);
        when(productRepository.findAll(pageable)).thenReturn(page);

        PagedResponse<ProductResponse> result = productService.getAllProducts(pageable, null);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).getProductName()).isEqualTo("Test Widget");
        verify(productRepository).findAll(pageable);
    }

    @Test
    @DisplayName("getAllProducts – delegates to search query when search term provided")
    void getAllProducts_withSearch_callsSearchMethod() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Product> page = new PageImpl<>(List.of(sampleProduct), pageable, 1);
        when(productRepository.findByProductNameContainingIgnoreCase("Widget", pageable))
                .thenReturn(page);

        PagedResponse<ProductResponse> result = productService.getAllProducts(pageable, "Widget");

        assertThat(result.getContent()).hasSize(1);
        verify(productRepository).findByProductNameContainingIgnoreCase("Widget", pageable);
        verify(productRepository, never()).findAll(any(Pageable.class));
    }

    // ----------------------------------------------------------------
    // getProductById
    // ----------------------------------------------------------------

    @Test
    @DisplayName("getProductById – returns product when found")
    void getProductById_found_returnsResponse() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));

        ProductResponse response = productService.getProductById(1L);

        assertThat(response.getProductId()).isEqualTo(1L);
        assertThat(response.getProductName()).isEqualTo("Test Widget");
    }

    @Test
    @DisplayName("getProductById – throws ResourceNotFoundException when not found")
    void getProductById_notFound_throws() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Product");
    }

    // ----------------------------------------------------------------
    // createProduct
    // ----------------------------------------------------------------

    @Test
    @DisplayName("createProduct – persists and returns the new product")
    void createProduct_validRequest_returnsCreated() {
        ProductRequest request = new ProductRequest();
        request.setProductName("New Widget");

        Product saved = Product.builder()
                .productId(2L)
                .productName("New Widget")
                .createdBy("admin")
                .createdOn(LocalDateTime.now())
                .build();

        when(productRepository.save(any(Product.class))).thenReturn(saved);

        ProductResponse response = productService.createProduct(request, "admin");

        assertThat(response.getProductId()).isEqualTo(2L);
        assertThat(response.getProductName()).isEqualTo("New Widget");
        assertThat(response.getCreatedBy()).isEqualTo("admin");
        verify(productRepository).save(any(Product.class));
    }

    // ----------------------------------------------------------------
    // updateProduct
    // ----------------------------------------------------------------

    @Test
    @DisplayName("updateProduct – updates name and modifiedBy")
    void updateProduct_existingProduct_returnsUpdated() {
        ProductRequest request = new ProductRequest();
        request.setProductName("Updated Widget");

        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductResponse response = productService.updateProduct(1L, request, "editor");

        assertThat(response.getProductName()).isEqualTo("Updated Widget");
        assertThat(response.getModifiedBy()).isEqualTo("editor");
    }

    @Test
    @DisplayName("updateProduct – throws when product not found")
    void updateProduct_notFound_throws() {
        ProductRequest request = new ProductRequest();
        request.setProductName("Ghost");

        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.updateProduct(99L, request, "editor"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ----------------------------------------------------------------
    // deleteProduct
    // ----------------------------------------------------------------

    @Test
    @DisplayName("deleteProduct – deletes when product exists")
    void deleteProduct_exists_callsDelete() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));
        doNothing().when(productRepository).delete(sampleProduct);

        productService.deleteProduct(1L);

        verify(productRepository).delete(sampleProduct);
    }

    @Test
    @DisplayName("deleteProduct – throws when product not found")
    void deleteProduct_notFound_throws() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.deleteProduct(99L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(productRepository, never()).delete(any());
    }
}
