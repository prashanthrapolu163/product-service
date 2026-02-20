package com.product.main.controller;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.product.main.request.ItemRequest;
import com.product.main.request.ProductRequest;
import com.product.main.response.ApiResponse;
import com.product.main.response.ItemResponse;
import com.product.main.response.PagedResponse;
import com.product.main.response.ProductResponse;
import com.product.main.service.ItemService;
import com.product.main.service.ProductService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Controller for product resource endpoints. Supports full CRUD on products and
 * read/write on their items.
 *
 * Access control (defined in SecurityConfig): - GET endpoints: ROLE_USER or
 * ROLE_ADMIN - POST/PUT/DELETE: ROLE_ADMIN only
 */
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
@Tag(name = "Products", description = "Product management endpoints")
@SecurityRequirement(name = "bearerAuth")
public class ProductController {

	private final ProductService productService;
	private final ItemService itemService;

	// ================================================================
	// PRODUCT ENDPOINTS
	// ================================================================

	/**
	 * GET /api/v1/products Retrieve a paginated list of all products. Supports
	 * optional 'search' query param for name filtering.
	 *
	 * @param page   zero-based page index (default 0)
	 * @param size   number of items per page (default 10)
	 * @param sortBy field to sort by (default "id")
	 * @param dir    sort direction: "asc" or "desc" (default "asc")
	 * @param search optional product name filter
	 */
	@GetMapping
	@Operation(summary = "List all products", description = "Returns a paginated, optionally filtered list of products")
	public ResponseEntity<ApiResponse<PagedResponse<ProductResponse>>> getAllProducts(
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size,
			@RequestParam(defaultValue = "productId") String sortBy, @RequestParam(defaultValue = "asc") String dir,
			@RequestParam(required = false) String search) {

		Sort sort = dir.equalsIgnoreCase("desc") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
		Pageable pageable = PageRequest.of(page, size, sort);

		PagedResponse<ProductResponse> result = productService.getAllProducts(pageable, search);
		return ResponseEntity.ok(ApiResponse.success(result));
	}

	/**
	 * GET /api/v1/products/{id} Retrieve a single product by its ID.
	 *
	 * @param id the product ID
	 */
	@GetMapping("/{id}")
	@Operation(summary = "Get product by ID", description = "Returns a single product matching the given ID")
	public ResponseEntity<ApiResponse<ProductResponse>> getProductById(@PathVariable Long id) {
		ProductResponse product = productService.getProductById(id);
		return ResponseEntity.ok(ApiResponse.success(product));
	}

	/**
	 * POST /api/v1/products Create a new product. Requires ROLE_ADMIN. The
	 * 'createdBy' field is set to the authenticated user's username.
	 *
	 * @param request     validated product payload
	 * @param userDetails the authenticated principal
	 */
	@PostMapping
	@Operation(summary = "Create a product", description = "Create a new product record (ADMIN only)")
	public ResponseEntity<ApiResponse<ProductResponse>> createProduct(@Valid @RequestBody ProductRequest request,
			@AuthenticationPrincipal UserDetails userDetails) {

		ProductResponse created = productService.createProduct(request, userDetails.getUsername());
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.success("Product created successfully", created));
	}

	/**
	 * PUT /api/v1/products/{id} Update an existing product's name. Requires
	 * ROLE_ADMIN.
	 *
	 * @param id          the product ID
	 * @param request     validated update payload
	 * @param userDetails the authenticated principal
	 */
	@PutMapping("/{id}")
	@Operation(summary = "Update a product", description = "Update an existing product by ID (ADMIN only)")
	public ResponseEntity<ApiResponse<ProductResponse>> updateProduct(@PathVariable Long id,
			@Valid @RequestBody ProductRequest request, @AuthenticationPrincipal UserDetails userDetails) {

		ProductResponse updated = productService.updateProduct(id, request, userDetails.getUsername());
		return ResponseEntity.ok(ApiResponse.success("Product updated successfully", updated));
	}

	/**
	 * DELETE /api/v1/products/{id} Delete a product and all associated items.
	 * Requires ROLE_ADMIN.
	 *
	 * @param id the product ID
	 */
	@DeleteMapping("/{id}")
	@Operation(summary = "Delete a product", description = "Delete a product and all its items by ID (ADMIN only)")
	public ResponseEntity<ApiResponse<Void>> deleteProduct(@PathVariable Long id) {
		productService.deleteProduct(id);
		return ResponseEntity.ok(ApiResponse.success("Product deleted successfully", null));
	}

	// ================================================================
	// ITEM ENDPOINTS (nested under products)
	// ================================================================

	/**
	 * GET /api/v1/products/{id}/items Retrieve paginated items belonging to a
	 * specific product.
	 *
	 * @param id   the product ID
	 * @param page zero-based page index
	 * @param size number of items per page
	 */
	@GetMapping("/{id}/items")
	@Operation(summary = "List items for a product", description = "Returns paginated items belonging to the specified product")
	public ResponseEntity<ApiResponse<PagedResponse<ItemResponse>>> getProductItems(@PathVariable Long id,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {

		Pageable pageable = PageRequest.of(page, size, Sort.by("productId").ascending());
		PagedResponse<ItemResponse> items = itemService.getItemsByProduct(id, pageable);
		return ResponseEntity.ok(ApiResponse.success(items));
	}

	/**
	 * POST /api/v1/products/{id}/items Add a new item to an existing product.
	 * Requires ROLE_ADMIN.
	 *
	 * @param id      the product ID
	 * @param request validated item payload
	 */
	@PostMapping("/{id}/items")
	@Operation(summary = "Add an item to a product", description = "Create and associate a new item with the given product (ADMIN only)")
	public ResponseEntity<ApiResponse<ItemResponse>> addItemToProduct(@PathVariable Long id,
			@Valid @RequestBody ItemRequest request) {

		ItemResponse created = itemService.addItem(id, request);
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Item added successfully", created));
	}

	/**
	 * PUT /api/v1/products/{id}/items/{itemId} Update the quantity of an existing
	 * item. Requires ROLE_ADMIN.
	 *
	 * @param id      the product ID
	 * @param itemId  the item ID
	 * @param request validated update payload
	 */
	@PutMapping("/{id}/items/{itemId}")
	@Operation(summary = "Update an item", description = "Update the quantity of an item belonging to the specified product (ADMIN only)")
	public ResponseEntity<ApiResponse<ItemResponse>> updateItem(@PathVariable Long id, @PathVariable Long itemId,
			@Valid @RequestBody ItemRequest request) {

		ItemResponse updated = itemService.updateItem(id, itemId, request);
		return ResponseEntity.ok(ApiResponse.success("Item updated successfully", updated));
	}

	/**
	 * DELETE /api/v1/products/{id}/items/{itemId} Remove an item from a product.
	 * Requires ROLE_ADMIN.
	 *
	 * @param id     the product ID
	 * @param itemId the item ID
	 */
	@DeleteMapping("/{id}/items/{itemId}")
	@Operation(summary = "Delete an item", description = "Remove an item from the specified product (ADMIN only)")
	public ResponseEntity<ApiResponse<Void>> deleteItem(@PathVariable Long id, @PathVariable Long itemId) {

		itemService.deleteItem(id, itemId);
		return ResponseEntity.ok(ApiResponse.success("Item deleted successfully", null));
	}
}
