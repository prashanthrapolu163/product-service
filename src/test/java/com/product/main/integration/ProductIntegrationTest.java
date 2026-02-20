package com.product.main.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.product.main.entity.Role;
import com.product.main.entity.User;
import com.product.main.repository.RoleRepository;
import com.product.main.repository.UserRepository;
import com.product.main.request.LoginRequest;
import com.product.main.request.ProductRequest;

/**
 * Full-stack integration test using the H2 in-memory database.
 * Verifies the complete request-response cycle for Product endpoints.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ProductIntegrationTest {

    @Autowired 
    private MockMvc mockMvc;
    @Autowired 
    private ObjectMapper objectMapper;
    @Autowired 
    private RoleRepository roleRepository;
    @Autowired 
    private UserRepository userRepository;
    @Autowired 
    private PasswordEncoder passwordEncoder;

    private static String adminToken;
    private static String userToken;
    private static Long   createdProductId;

    @BeforeEach
    void setup() {
        // Seed roles and test users on first run
        if (!roleRepository.existsById(1)) {
            Role adminRole = roleRepository.save(Role.builder().roleName("ROLE_ADMIN").build());
            Role userRole  = roleRepository.save(Role.builder().roleName("ROLE_USER").build());

            userRepository.save(User.builder()
                    .userName("testadmin")
                    .email("admin@test.com")
                    .password(passwordEncoder.encode("admin123"))
                    .roles(Set.of(adminRole))
                    .build());

            userRepository.save(User.builder()
                    .userName("testuser")
                    .email("user@test.com")
                    .password(passwordEncoder.encode("user123"))
                    .roles(Set.of(userRole))
                    .build());
        }
    }

    // ----------------------------------------------------------------
    // Auth flow
    // ----------------------------------------------------------------

    @Test
    @Order(1)
    @DisplayName("Admin login returns JWT token")
    void adminLogin_returnsToken() throws Exception {
        LoginRequest login = new LoginRequest();
        login.setUserName("testadmin");
        login.setPassword("admin123");

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").exists())
                .andReturn();

        String body = result.getResponse().getContentAsString();
        adminToken = objectMapper.readTree(body)
                .path("data").path("accessToken").asText();
    }

    @Test
    @Order(2)
    @DisplayName("Regular user login returns JWT token")
    void userLogin_returnsToken() throws Exception {
        LoginRequest login = new LoginRequest();
        login.setUserName("testuser");
        login.setPassword("user123");

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn();

        String body = result.getResponse().getContentAsString();
        userToken = objectMapper.readTree(body)
                .path("data").path("accessToken").asText();
    }

    // ----------------------------------------------------------------
    // Product CRUD integration
    // ----------------------------------------------------------------

    @Test
    @Order(3)
    @DisplayName("Admin can create a product")
    void createProduct_asAdmin_returns201() throws Exception {
        ProductRequest request = new ProductRequest();
        request.setProductName("Integration Widget");

        MvcResult result = mockMvc.perform(post("/api/v1/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.productName").value("Integration Widget"))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        createdProductId = objectMapper.readTree(body)
                .path("data").path("id").asLong();
    }

    @Test
    @Order(4)
    @DisplayName("User can list products")
    void listProducts_asUser_returns200() throws Exception {
        mockMvc.perform(get("/api/v1/products")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray());
    }

    @Test
    @Order(5)
    @DisplayName("User can get product by ID")
    void getProductById_asUser_returns200() throws Exception {
        mockMvc.perform(get("/api/v1/products/" + createdProductId)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(createdProductId));
    }

    @Test
    @Order(6)
    @DisplayName("Admin can update a product")
    void updateProduct_asAdmin_returns200() throws Exception {
        ProductRequest request = new ProductRequest();
        request.setProductName("Updated Integration Widget");

        mockMvc.perform(put("/api/v1/products/" + createdProductId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.productName").value("Updated Integration Widget"));
    }

    @Test
    @Order(7)
    @DisplayName("Regular user cannot create a product (403)")
    void createProduct_asUser_returns403() throws Exception {
        ProductRequest request = new ProductRequest();
        request.setProductName("Unauthorized Widget");

        mockMvc.perform(post("/api/v1/products")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @Order(8)
    @DisplayName("Admin can delete a product")
    void deleteProduct_asAdmin_returns200() throws Exception {
        mockMvc.perform(delete("/api/v1/products/" + createdProductId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @Order(9)
    @DisplayName("Deleted product returns 404")
    void getDeletedProduct_returns404() throws Exception {
        mockMvc.perform(get("/api/v1/products/" + createdProductId)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @Order(10)
    @DisplayName("Unauthenticated request returns 401")
    void listProducts_noToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isUnauthorized());
    }
}
