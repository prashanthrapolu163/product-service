package com.product.main.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.product.main.exception.ResourceNotFoundException;
import com.product.main.request.ProductRequest;
import com.product.main.response.PagedResponse;
import com.product.main.response.ProductResponse;
import com.product.main.service.ItemService;
import com.product.main.service.ProductService;

/**
 * Controller unit tests for ProductController using WebMvcTest.
 * Security context is mocked; service layer is stubbed with Mockito.
 */
@WebMvcTest(ProductController.class)
@ActiveProfiles("test")
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProductService productService;

    @MockBean
    private ItemService itemService;

    // Required by SecurityConfig
    @MockBean
    private com.product.main.security.JwtUtils jwtUtils;

    @MockBean
    private com.product.main.security.JwtAuthenticationFilter jwtAuthFilter;

    @MockBean
    private org.springframework.security.core.userdetails.UserDetailsService userDetailsService;

    private ProductResponse sampleResponse;

    @BeforeEach
    void setUp() {
        sampleResponse = ProductResponse.builder()
                .productId(1L)
                .productName("Test Widget")
                .createdBy("admin")
                .createdOn(LocalDateTime.now())
                .build();
    }

    // ----------------------------------------------------------------
    // GET /api/v1/products
    // ----------------------------------------------------------------

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("GET /products – returns 200 with paginated list")
    void getAllProducts_returnsOk() throws Exception {
        PagedResponse<ProductResponse> paged = PagedResponse.<ProductResponse>builder()
                .content(List.of(sampleResponse))
                .pageNumber(0).pageSize(10)
                .totalElements(1).totalPages(1).last(true)
                .build();

        when(productService.getAllProducts(any(), isNull())).thenReturn(paged);

        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].productName").value("Test Widget"));
    }

    // ----------------------------------------------------------------
    // GET /api/v1/products/{id}
    // ----------------------------------------------------------------

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("GET /products/{id} – returns 200 when found")
    void getProductById_found_returnsOk() throws Exception {
        when(productService.getProductById(1L)).thenReturn(sampleResponse);

        mockMvc.perform(get("/api/v1/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.productName").value("Test Widget"));
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("GET /products/{id} – returns 404 when not found")
    void getProductById_notFound_returns404() throws Exception {
        when(productService.getProductById(99L))
                .thenThrow(new ResourceNotFoundException("Product", "id", 99L));

        mockMvc.perform(get("/api/v1/products/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    // ----------------------------------------------------------------
    // POST /api/v1/products
    // ----------------------------------------------------------------

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    @DisplayName("POST /products – returns 201 on valid create")
    void createProduct_validRequest_returns201() throws Exception {
        ProductRequest request = new ProductRequest();
        request.setProductName("New Widget");

        when(productService.createProduct(any(), eq("admin"))).thenReturn(sampleResponse);

        mockMvc.perform(post("/api/v1/products")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.productName").value("Test Widget"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    @DisplayName("POST /products – returns 400 when name is blank")
    void createProduct_blankName_returns400() throws Exception {
        ProductRequest request = new ProductRequest();
        request.setProductName("   ");

        mockMvc.perform(post("/api/v1/products")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    // ----------------------------------------------------------------
    // PUT /api/v1/products/{id}
    // ----------------------------------------------------------------

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    @DisplayName("PUT /products/{id} – returns 200 on valid update")
    void updateProduct_validRequest_returnsOk() throws Exception {
        ProductRequest request = new ProductRequest();
        request.setProductName("Updated Widget");

        ProductResponse updated = ProductResponse.builder()
                .productId(1L).productName("Updated Widget")
                .createdBy("admin").createdOn(LocalDateTime.now())
                .modifiedBy("admin").build();

        when(productService.updateProduct(eq(1L), any(), eq("admin"))).thenReturn(updated);

        mockMvc.perform(put("/api/v1/products/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.productName").value("Updated Widget"));
    }

    // ----------------------------------------------------------------
    // DELETE /api/v1/products/{id}
    // ----------------------------------------------------------------

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("DELETE /products/{id} – returns 200 on success")
    void deleteProduct_exists_returnsOk() throws Exception {
        doNothing().when(productService).deleteProduct(1L);

        mockMvc.perform(delete("/api/v1/products/1").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
