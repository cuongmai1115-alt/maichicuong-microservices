package com.example.inventoryservice.service;

import com.example.inventoryservice.client.ProductClient;
import com.example.inventoryservice.dto.InventoryResponse;
import com.example.inventoryservice.dto.InventoryResultMessage;
import com.example.inventoryservice.dto.InventoryTransactionResponse;
import com.example.inventoryservice.dto.OrderCancelledMessage;
import com.example.inventoryservice.dto.OrderCreatedMessage;
import com.example.inventoryservice.dto.PageResponse;
import com.example.inventoryservice.dto.ProductResponse;
import com.example.inventoryservice.dto.StockAdjustRequest;
import com.example.inventoryservice.entity.Inventory;
import com.example.inventoryservice.entity.InventoryTransaction;
import com.example.inventoryservice.entity.InventoryTransactionType;
import com.example.inventoryservice.repository.InventoryRepository;
import com.example.inventoryservice.repository.InventoryTransactionRepository;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final InventoryRepository inventoryRepository;
    private final InventoryTransactionRepository transactionRepository;
    private final ProductClient productClient;

    public InventoryService(InventoryRepository inventoryRepository,
                            InventoryTransactionRepository transactionRepository,
                            ProductClient productClient) {
        this.inventoryRepository = inventoryRepository;
        this.transactionRepository = transactionRepository;
        this.productClient = productClient;
    }

    public PageResponse<InventoryResponse> search(Long productId, Boolean lowStock, int threshold, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.ASC, "productId"));
        return PageResponse.of(inventoryRepository.search(productId, lowStock, Math.max(threshold, 0), pageable)
                .map(this::toResponse));
    }

    public InventoryResponse getByProductId(Long productId) {
        Inventory inventory = inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Không tìm thấy tồn kho cho sản phẩm: " + productId));
        return toResponse(inventory);
    }

    public PageResponse<InventoryTransactionResponse> getTransactions(Long productId, Long orderId,
                                                                      InventoryTransactionType type,
                                                                      int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "id"));
        return PageResponse.of(transactionRepository.search(productId, orderId, type, pageable)
                .map(this::toTransactionResponse));
    }

    // Nhập kho: gọi RestClient sang Product Service kiểm tra sản phẩm tồn tại trước khi cộng tồn
    @Transactional
    public InventoryResponse importStock(StockAdjustRequest request) {
        ProductResponse product = productClient.getById(request.productId());
        if (product == null || product.id() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Không tìm thấy sản phẩm: " + request.productId());
        }

        Inventory inventory = inventoryRepository.findByProductIdForUpdate(request.productId())
                .orElseGet(() -> {
                    Inventory created = new Inventory();
                    created.setProductId(request.productId());
                    created.setStockQuantity(0);
                    created.setReservedQuantity(0);
                    return created;
                });

        inventory.setStockQuantity(inventory.getStockQuantity() + request.quantity());
        inventory.setUpdatedAt(LocalDateTime.now());
        Inventory saved = inventoryRepository.saveAndFlush(inventory);

        recordTransaction(saved.getProductId(), null, InventoryTransactionType.IMPORT, request.quantity(),
                trimOrDefault(request.note(), "Nhập kho sản phẩm " + product.name()));
        log.info("Nhập kho sản phẩm {} (+{}) -> tồn thực tế: {}, có thể bán: {}",
                saved.getProductId(), request.quantity(), saved.getStockQuantity(), saved.getAvailableQuantity());
        return toResponse(saved);
    }

    // Xuất kho thủ công: kiểm tra tồn có thể bán đủ trước khi xuất
    @Transactional
    public InventoryResponse exportStock(StockAdjustRequest request) {
        Inventory inventory = inventoryRepository.findByProductIdForUpdate(request.productId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Không tìm thấy tồn kho cho sản phẩm: " + request.productId()));

        if (inventory.getAvailableQuantity() < request.quantity()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Tồn có thể bán không đủ (còn " + inventory.getAvailableQuantity()
                            + ", yêu cầu xuất " + request.quantity() + ")");
        }

        inventory.setStockQuantity(inventory.getStockQuantity() - request.quantity());
        inventory.setUpdatedAt(LocalDateTime.now());
        Inventory saved = inventoryRepository.saveAndFlush(inventory);

        recordTransaction(saved.getProductId(), null, InventoryTransactionType.EXPORT, request.quantity(),
                trimOrDefault(request.note(), "Xuất kho"));
        log.info("Xuất kho sản phẩm {} (-{}) -> tồn thực tế: {}, có thể bán: {}",
                saved.getProductId(), request.quantity(), saved.getStockQuantity(), saved.getAvailableQuantity());
        return toResponse(saved);
    }

    // RabbitMQ Consumer: giữ hàng khi Order Service tạo đơn (có chống xử lý trùng lặp theo orderId)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public InventoryResultMessage reserveForOrder(OrderCreatedMessage message) {
        String error = validate(message);
        if (error != null) {
            log.warn("Message OrderCreated không hợp lệ: {} -> bỏ qua", error);
            Long orderId = (message == null) ? null : message.orderId();
            return new InventoryResultMessage(orderId, false, error);
        }

        // Khóa theo thứ tự mã sản phẩm để các đơn đồng thời không giữ vượt tồn.
        Map<Long, Inventory> inventories = new LinkedHashMap<>();
        String missingReason = null;
        for (OrderCreatedMessage.Item item : message.items().stream()
                .sorted(Comparator.comparing(OrderCreatedMessage.Item::productId)).toList()) {
            Inventory inventory = inventoryRepository.findByProductIdForUpdate(item.productId()).orElse(null);
            if (inventory == null) {
                missingReason = "Sản phẩm " + item.productId() + " chưa có dữ liệu tồn kho";
            } else {
                inventories.put(item.productId(), inventory);
            }
        }

        // Kiểm tra sau khi khóa để xử lý cả hai message trùng đến đồng thời.
        if (transactionRepository.existsByOrderIdAndType(message.orderId(), InventoryTransactionType.RESERVE)) {
            log.info("Đơn hàng {} đã được giữ kho trước đó -> bỏ qua Message trùng lặp", message.orderId());
            return new InventoryResultMessage(message.orderId(), true, null);
        }
        var previousRejection = transactionRepository.findFirstByOrderIdAndTypeOrderByIdAsc(
                message.orderId(), InventoryTransactionType.RESERVE_REJECTED);
        if (previousRejection.isPresent()) {
            return new InventoryResultMessage(message.orderId(), false, previousRejection.get().getNote());
        }
        if (missingReason != null) {
            return rejectReservation(message, missingReason);
        }

        for (OrderCreatedMessage.Item item : message.items()) {
            Inventory inventory = inventories.get(item.productId());
            if (inventory.getAvailableQuantity() < item.quantity()) {
                String reason = "Sản phẩm " + item.productId() + " không đủ tồn có thể bán (còn "
                        + inventory.getAvailableQuantity() + ", cần " + item.quantity() + ")";
                log.warn("Đơn {}: {} -> từ chối giữ hàng", message.orderId(), reason);
                return rejectReservation(message, reason);
            }
        }

        LocalDateTime now = LocalDateTime.now();
        for (OrderCreatedMessage.Item item : message.items()) {
            Inventory inventory = inventories.get(item.productId());
            int qty = item.quantity();
            inventory.setReservedQuantity(inventory.getReservedQuantity() + qty);
            inventory.setUpdatedAt(now);
            recordTransaction(inventory.getProductId(), message.orderId(), InventoryTransactionType.RESERVE,
                    qty, "Giữ hàng cho đơn #" + message.orderId());
            log.info("Giữ kho sản phẩm {} (+{} đang giữ) cho đơn {} -> có thể bán còn {}",
                    inventory.getProductId(), qty, message.orderId(), inventory.getAvailableQuantity());
        }
        inventoryRepository.saveAll(inventories.values());
        return new InventoryResultMessage(message.orderId(), true, null);
    }

    private InventoryResultMessage rejectReservation(OrderCreatedMessage message, String reason) {
        recordTransaction(message.items().get(0).productId(), message.orderId(),
                InventoryTransactionType.RESERVE_REJECTED, 0, reason);
        return new InventoryResultMessage(message.orderId(), false, reason);
    }

    // RabbitMQ Consumer: hoàn lại số lượng đang giữ khi đơn hàng bị hủy (chống trùng lặp theo orderId)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void releaseForCancelledOrder(OrderCancelledMessage message) {
        if (message == null || message.orderId() == null || message.orderId() <= 0) {
            log.warn("Message OrderCancelled không hợp lệ -> bỏ qua");
            return;
        }
        settleReservation(message.orderId(), InventoryTransactionType.RELEASE);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public InventoryResultMessage fulfillOrder(Long orderId) {
        if (orderId == null || orderId <= 0) {
            return new InventoryResultMessage(null, false, "Mã đơn không hợp lệ", "FULFILL");
        }
        String error = settleReservation(orderId, InventoryTransactionType.FULFILL);
        return new InventoryResultMessage(orderId, error == null, error, "FULFILL");
    }

    // Khóa các dòng tồn của đơn trước khi kiểm tra trùng lặp và cập nhật số lượng.
    private String settleReservation(Long orderId, InventoryTransactionType action) {
        List<InventoryTransaction> reservations = transactionRepository.findAllByOrderIdAndTypeOrderByProductIdAsc(
                orderId, InventoryTransactionType.RESERVE);
        if (reservations.isEmpty()) {
            return "Đơn hàng chưa giữ kho";
        }
        Map<Long, Inventory> inventories = new LinkedHashMap<>();
        for (InventoryTransaction reservation : reservations) {
            Inventory inventory = inventoryRepository.findByProductIdForUpdate(reservation.getProductId())
                    .orElseThrow(() -> new IllegalStateException("Không tìm thấy tồn kho đã giữ"));
            inventories.put(reservation.getProductId(), inventory);
        }
        if (transactionRepository.existsByOrderIdAndType(orderId, action)) {
            return null;
        }
        boolean fulfill = action == InventoryTransactionType.FULFILL;
        InventoryTransactionType opposite = fulfill ? InventoryTransactionType.RELEASE : InventoryTransactionType.FULFILL;
        if (transactionRepository.existsByOrderIdAndType(orderId, opposite)) {
            return "Tồn giữ của đơn đã được xử lý theo trạng thái khác";
        }
        LocalDateTime now = LocalDateTime.now();
        for (InventoryTransaction reservation : reservations) {
            Inventory inventory = inventories.get(reservation.getProductId());
            int quantity = reservation.getQuantity();
            if (inventory.getReservedQuantity() < quantity || (fulfill && inventory.getStockQuantity() < quantity)) {
                throw new IllegalStateException("Số lượng đã giữ không khớp dữ liệu tồn kho");
            }
            inventory.setReservedQuantity(inventory.getReservedQuantity() - quantity);
            if (fulfill) inventory.setStockQuantity(inventory.getStockQuantity() - quantity);
            inventory.setUpdatedAt(now);
            String note = fulfill ? "Xuất kho cho đơn #" : "Hoàn giữ hàng do hủy đơn #";
            recordTransaction(inventory.getProductId(), orderId, action, quantity, note + orderId);
        }
        return null;
    }

    public List<Inventory> findLowStockItems(int threshold) {
        return inventoryRepository.findLowStock(threshold);
    }

    private void recordTransaction(Long productId, Long orderId, InventoryTransactionType type, int qty, String note) {
        InventoryTransaction tx = new InventoryTransaction();
        tx.setProductId(productId);
        tx.setOrderId(orderId);
        tx.setType(type);
        tx.setQuantity(qty);
        tx.setNote(note);
        transactionRepository.save(tx);
    }

    private String validate(OrderCreatedMessage message) {
        if (message == null || message.orderId() == null || message.orderId() <= 0) {
            return "orderId không hợp lệ";
        }
        if (message.items() == null || message.items().isEmpty()) {
            return "đơn hàng không có sản phẩm";
        }
        HashSet<Long> productIds = new HashSet<>();
        for (OrderCreatedMessage.Item item : message.items()) {
            if (item == null || item.productId() == null || item.productId() <= 0) {
                return "productId không hợp lệ";
            }
            if (item.quantity() == null || item.quantity() <= 0) {
                return "số lượng của sản phẩm " + item.productId() + " phải lớn hơn 0";
            }
            if (!productIds.add(item.productId())) {
                return "Sản phẩm bị lặp trong đơn hàng";
            }
        }
        return null;
    }

    private String trimOrDefault(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value.trim();
    }

    private InventoryResponse toResponse(Inventory i) {
        return new InventoryResponse(i.getId(), i.getProductId(), i.getStockQuantity(),
                i.getReservedQuantity(), i.getAvailableQuantity(), i.getUpdatedAt());
    }

    private InventoryTransactionResponse toTransactionResponse(InventoryTransaction t) {
        return new InventoryTransactionResponse(t.getId(), t.getProductId(), t.getOrderId(),
                t.getType(), t.getQuantity(), t.getNote(), t.getCreatedAt());
    }
}
