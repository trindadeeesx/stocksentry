package com.trindadeeesx.stocksentry.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.trindadeeesx.stocksentry.application.product.ProductService;
import com.trindadeeesx.stocksentry.web.dto.product.MinStockRequest;
import com.trindadeeesx.stocksentry.web.dto.product.ProductRequest;
import com.trindadeeesx.stocksentry.web.dto.product.ProductResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "Products", description = "Catalog of the company, with current and minimum stock. A product is critical when current stock is below the minimum.")
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @Operation(summary = "Create a product")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@RequestBody @Valid ProductRequest request) {
        return productService.create(request);
    }

    @Operation(summary = "List products", description = "Paginated and sortable (`page`, `size`, `sort`).")
    @GetMapping
    public Page<ProductResponse> findAll(Pageable pageable) {
        return productService.findAll(pageable);
    }

    @Operation(summary = "Get a product")
    @GetMapping("/{id}")
    public ProductResponse findById(@PathVariable UUID id) {
        return productService.findById(id);
    }

    @Operation(summary = "Update a product")
    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable UUID id,
                                  @RequestBody @Valid ProductRequest request) {
        return productService.update(id, request);
    }

    @Operation(summary = "Change the minimum stock", description = "Crossing the minimum in either direction triggers the critical-stock alert or resets it.")
    @PatchMapping("/{id}/min-stock")
    public ProductResponse updateMinStock(@PathVariable UUID id,
                                          @RequestBody @Valid MinStockRequest request) {
        return productService.updateMinStock(id, request.getMinStock());
    }

    @Operation(summary = "Deactivate a product", description = "Soft delete: the product leaves the listings but its history is kept.")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        productService.delete(id);
    }

    @Operation(summary = "Delete a product permanently")
    @DeleteMapping("/{id}/hard")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void hardDelete(@PathVariable UUID id) {
        productService.hardDelete(id);
    }

    @Operation(summary = "List critical products", description = "Products whose current stock is below the minimum. Cached per company in Redis.")
    @GetMapping("/critical")
    public List<ProductResponse> critical() {
        return productService.findCritical();
    }

    @Operation(summary = "List products out of stock")
    @GetMapping("/out-of-stock")
    public List<ProductResponse> outOfStock() {
        return productService.findOutOfStock();
    }
}