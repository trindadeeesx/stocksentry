package com.trindadeeesx.stocksentry.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.trindadeeesx.stocksentry.application.stock.StockService;
import com.trindadeeesx.stocksentry.web.dto.stock.MovementRequest;
import com.trindadeeesx.stocksentry.web.dto.stock.MovementResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Stock movements", description = "Entries, exits and adjustments. Every movement records the stock before and after, and who made it.")
@RestController
@RequiredArgsConstructor
public class StockController {

    private final StockService stockService;

    @Operation(summary = "Register a movement", description = "Locks the product row (`SELECT ... FOR UPDATE`), so concurrent movements are serialized: an exit never takes stock below zero (400) and no update is lost. Dropping below the minimum publishes an alert after the transaction commits.")
    @PostMapping("/api/v1/products/{productId}/movements")
    @ResponseStatus(HttpStatus.CREATED)
    public MovementResponse registerMovement(@PathVariable UUID productId,
                                             @RequestBody @Valid MovementRequest request) {
        return stockService.registerMovement(productId, request);
    }

    @Operation(summary = "Movements of a product", description = "Newest first, paginated.")
    @GetMapping("/api/v1/products/{productId}/movements")
    public Page<MovementResponse> findByProduct(@PathVariable UUID productId,
                                                Pageable pageable) {
        return stockService.findByProduct(productId, pageable);
    }

    @Operation(summary = "All movements", description = "Every movement of the company, newest first, paginated.")
    @GetMapping("/api/v1/movements")
    public Page<MovementResponse> findAll(Pageable pageable) {
        return stockService.findAll(pageable);
    }
}