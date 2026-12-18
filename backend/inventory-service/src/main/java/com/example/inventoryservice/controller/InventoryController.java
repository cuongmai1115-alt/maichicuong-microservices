package com.example.inventoryservice.controller;

import com.example.inventoryservice.dto.InventoryResponse;
import com.example.inventoryservice.dto.InventoryTransactionResponse;
import com.example.inventoryservice.dto.PageResponse;
import com.example.inventoryservice.dto.StockAdjustRequest;
import com.example.inventoryservice.entity.InventoryTransactionType;
import com.example.inventoryservice.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService service;

    public InventoryController(InventoryService service) {
        this.service = service;
    }

    // GET /api/inventory?productId=1&lowStock=true&threshold=5&page=0&size=10
    @GetMapping
    public PageResponse<InventoryResponse> search(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) Boolean lowStock,
            @RequestParam(defaultValue = "5") int threshold,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return service.search(productId, lowStock, threshold, page, size);
    }

    @GetMapping("/{productId}")
    public InventoryResponse getByProductId(@PathVariable Long productId) {
        return service.getByProductId(productId);
    }

    @PostMapping("/import")
    public InventoryResponse importStock(@Valid @RequestBody StockAdjustRequest request) {
        return service.importStock(request);
    }

    @PostMapping("/export")
    public InventoryResponse exportStock(@Valid @RequestBody StockAdjustRequest request) {
        return service.exportStock(request);
    }

    @GetMapping("/transactions")
    public PageResponse<InventoryTransactionResponse> getTransactions(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) Long orderId,
            @RequestParam(required = false) InventoryTransactionType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.getTransactions(productId, orderId, type, page, size);
    }
}
