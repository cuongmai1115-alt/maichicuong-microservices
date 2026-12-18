package com.example.orderservice.service;

import com.example.orderservice.client.CustomerClient;
import com.example.orderservice.client.InventoryClient;
import com.example.orderservice.client.ProductClient;
import com.example.orderservice.dto.CustomerResponse;
import com.example.orderservice.dto.EmailMessage;
import com.example.orderservice.dto.InventoryResponse;
import com.example.orderservice.dto.InventoryResultMessage;
import com.example.orderservice.dto.OrderCancelledMessage;
import com.example.orderservice.dto.OrderCreatedMessage;
import com.example.orderservice.dto.OrderUpdateRequest;
import com.example.orderservice.dto.OrderDetailResponse;
import com.example.orderservice.dto.OrderItemRequest;
import com.example.orderservice.dto.OrderItemResponse;
import com.example.orderservice.dto.OrderRequest;
import com.example.orderservice.dto.OrderResponse;
import com.example.orderservice.dto.PaymentCompletedMessage;
import com.example.orderservice.dto.ProductResponse;
import com.example.orderservice.entity.Order;
import com.example.orderservice.entity.OrderItem;
import com.example.orderservice.messaging.OrderEventProducer;
import com.example.orderservice.messaging.EmailProducer;
import com.example.orderservice.repository.OrderItemRepository;
import com.example.orderservice.repository.OrderRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_DRAFT = "DRAFT";
    private static final String STATUS_CONFIRMED = "CONFIRMED";
    private static final String STATUS_REJECTED = "REJECTED";
    private static final String STATUS_CANCELLED = "CANCELLED";
    private static final String STATUS_DELIVERED = "DELIVERED";
    private static final String STATUS_COMPLETING = "COMPLETING";

    private static final String PAYMENT_UNPAID = "UNPAID";
    private static final String PAYMENT_PAID = "PAID";
    private static final String PAYMENT_REFUNDED = "REFUNDED";
    private static final String PAYMENT_REFUND_REQUESTED = "REFUND_REQUESTED";

    private final OrderRepository repository;
    private final OrderItemRepository orderItemRepository;
    private final ProductClient productClient;
    private final CustomerClient customerClient;
    private final InventoryClient inventoryClient;
    private final OrderEventProducer orderEventProducer;
    private final EmailProducer emailProducer;

    public OrderService(OrderRepository repository, OrderItemRepository orderItemRepository,
                        ProductClient productClient, CustomerClient customerClient,
                        InventoryClient inventoryClient, OrderEventProducer orderEventProducer,
                        EmailProducer emailProducer) {
        this.repository = repository;
        this.orderItemRepository = orderItemRepository;
        this.productClient = productClient;
        this.customerClient = customerClient;
        this.inventoryClient = inventoryClient;
        this.orderEventProducer = orderEventProducer;
        this.emailProducer = emailProducer;
    }

    public List<OrderDetailResponse> getAll() {
        return repository.findAll().stream().map(this::toDetailResponse).toList();
    }

    public Page<OrderDetailResponse> search(Long customerId, String status, String keyword, Pageable pageable) {
        String cleanStatus = status == null || status.isBlank() ? null : status.trim();
        String cleanKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return repository.search(customerId, cleanStatus, cleanKeyword, pageable).map(this::toDetailResponse);
    }

    public OrderDetailResponse getById(Long id) {
        return toDetailResponse(findOrderEntity(id));
    }

    @Transactional
    public OrderResponse createOrder(OrderRequest request) {
        ResolvedCustomer customer = resolveCustomer(request);

        if (request.items() == null || request.items().isEmpty()) {
            Order order = new Order();
            order.setCustomerId(customer.customerId());
            order.setCustomerName(customer.name());
            order.setCustomerPhone(customer.phone());
            order.setShippingAddress(customer.address());
            order.setTotalAmount(request.totalAmount());
            order.setPaymentStatus(PAYMENT_UNPAID);
            // API cũ hỗ trợ lưu nháp. Chỉ đơn được tạo từ danh sách sản phẩm mới vào quy trình giữ kho.
            order.setStatus(STATUS_DRAFT);
            Order savedOrder = repository.saveAndFlush(order);
            return new OrderResponse(savedOrder.getId(), savedOrder.getTotalAmount());
        }

        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (OrderItemRequest itemRequest : request.items()) {
            // Giao tiếp đồng bộ (RestClient): lấy thông tin sản phẩm từ Product Service
            ProductResponse product = productClient.getById(itemRequest.productId());
            if (product == null || product.id() == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Không tìm thấy sản phẩm: " + itemRequest.productId());
            }

            // Giao tiếp đồng bộ (RestClient): kiểm tra tồn có thể bán từ Inventory Service
            InventoryResponse inventory = inventoryClient.getByProductId(itemRequest.productId());
            int available = (inventory == null || inventory.availableQuantity() == null)
                    ? 0 : inventory.availableQuantity();
            if (available < itemRequest.quantity()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Sản phẩm " + product.name() + " chỉ còn " + available + " có thể bán trong kho");
            }

            BigDecimal unitPrice = product.price();
            BigDecimal itemAmount = unitPrice.multiply(BigDecimal.valueOf(itemRequest.quantity()));
            totalAmount = totalAmount.add(itemAmount);

            OrderItem orderItem = new OrderItem();
            orderItem.setProductId(product.id());
            orderItem.setProductName(product.name());
            orderItem.setQuantity(itemRequest.quantity());
            orderItem.setUnitPrice(unitPrice);
            orderItems.add(orderItem);
        }

        Order order = new Order();
        order.setCustomerId(customer.customerId());
        order.setCustomerName(customer.name());
        order.setCustomerPhone(customer.phone());
        order.setShippingAddress(customer.address());
        order.setTotalAmount(totalAmount);
        order.setPaymentStatus(PAYMENT_UNPAID);
        Order savedOrder = repository.saveAndFlush(order);

        orderItems.forEach(orderItem -> orderItem.setOrder(savedOrder));
        orderItemRepository.saveAll(orderItems);

        // Giao tiếp bất đồng bộ (RabbitMQ): yêu cầu Inventory Service giữ tồn kho
        List<OrderCreatedMessage.Item> messageItems = orderItems.stream()
                .map(item -> new OrderCreatedMessage.Item(item.getProductId(), item.getQuantity()))
                .toList();
        OrderCreatedMessage message = new OrderCreatedMessage(savedOrder.getId(), messageItems);
        sendAfterCommit(message);

        log.info("Tạo đơn hàng #{} (tổng tiền: {}, số sản phẩm: {})", savedOrder.getId(), totalAmount, orderItems.size());
        return new OrderResponse(savedOrder.getId(), totalAmount);
    }

    // Giao tiếp đồng bộ (RestClient): lấy hồ sơ và địa chỉ nhận hàng từ Customer Service khi có customerId
    private ResolvedCustomer resolveCustomer(OrderRequest request) {
        if (request.customerId() == null) {
            return new ResolvedCustomer(null, request.customerName().trim(),
                    request.customerPhone().trim(), request.shippingAddress().trim());
        }
        CustomerResponse customer = customerClient.getById(request.customerId());
        if (customer == null || customer.id() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Không tìm thấy khách hàng: " + request.customerId());
        }
        if (Boolean.FALSE.equals(customer.active())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Tài khoản khách hàng #" + customer.id() + " đang bị khóa");
        }

        CustomerResponse.AddressDto selectedAddress = pickAddress(customer.addresses(), request.addressId());
        String name = firstNonBlank(request.customerName(),
                selectedAddress != null ? selectedAddress.receiverName() : null,
                customer.fullName());
        String phone = firstNonBlank(request.customerPhone(),
                selectedAddress != null ? selectedAddress.receiverPhone() : null,
                customer.phone());
        String address = firstNonBlank(request.shippingAddress(),
                selectedAddress != null ? selectedAddress.addressLine() : null,
                null);
        if (address == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Khách hàng #" + customer.id() + " chưa có địa chỉ giao hàng");
        }
        return new ResolvedCustomer(customer.id(), name, phone, address);
    }

    private CustomerResponse.AddressDto pickAddress(List<CustomerResponse.AddressDto> addresses, Long addressId) {
        if (addresses == null || addresses.isEmpty()) {
            if (addressId != null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy địa chỉ: " + addressId);
            }
            return null;
        }
        if (addressId != null) {
            return addresses.stream()
                    .filter(a -> addressId.equals(a.id()))
                    .findFirst()
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Không tìm thấy địa chỉ " + addressId + " của khách hàng"));
        }
        return addresses.stream()
                .filter(a -> Boolean.TRUE.equals(a.isDefault()))
                .findFirst()
                .orElse(addresses.get(0));
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }

    private record ResolvedCustomer(Long customerId, String name, String phone, String address) {}

    // Chỉ gửi Message sau khi đơn hàng đã được lưu thành công vào CSDL
    private void sendAfterCommit(OrderCreatedMessage message) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                orderEventProducer.sendOrderCreated(message);
            }
        });
    }

    // Nhận kết quả từ Inventory Service: thành công -> CONFIRMED, thất bại -> REJECTED
    @Transactional
    public void updateStatusFromInventory(InventoryResultMessage result) {
        if (result == null || result.orderId() == null) {
            log.warn("Bỏ qua kết quả tồn kho không có orderId");
            return;
        }
        Order order = repository.findByIdForUpdate(result.orderId()).orElse(null);
        if (order == null) {
            log.warn("Không tìm thấy đơn hàng {} để cập nhật trạng thái tồn kho", result.orderId());
            return;
        }

        if ("FULFILL".equals(result.operation())) {
            if (STATUS_COMPLETING.equals(order.getStatus())) {
                if (result.success()) {
                    order.setStatus(STATUS_DELIVERED);
                } else {
                    log.warn("Chưa chốt được tồn kho của đơn {}: {}", order.getId(), result.reason());
                }
            }
            return;
        }

        // Đơn bị huỷ trong lúc chờ xử lý kho nhưng kho vẫn đã giữ -> gửi yêu cầu hoàn kho
        if (STATUS_CANCELLED.equals(order.getStatus())) {
            if (result.success()) {
                sendCancelledAfterCommit(order.getId());
            }
            return;
        }
        // Chỉ cập nhật đơn đang chờ xử lý kho (chống trùng lặp Message)
        if (!STATUS_PENDING.equals(order.getStatus())) {
            log.info("Đơn hàng {} đang ở trạng thái {}, bỏ qua kết quả tồn kho trùng lặp",
                    order.getId(), order.getStatus());
            return;
        }

        order.setStatus(result.success() ? STATUS_CONFIRMED : STATUS_REJECTED);
        repository.save(order);
        if (result.success() && order.getCustomerId() != null) {
            sendConfirmationAfterCommit(order.getId(), order.getCustomerId());
        }
        log.info("Đơn hàng #{} -> {}{}", order.getId(), order.getStatus(),
                result.success() ? "" : " (" + result.reason() + ")");
    }

    private void sendConfirmationAfterCommit(Long orderId, Long customerId) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    CustomerResponse customer = customerClient.getById(customerId);
                    if (customer.email() != null && !customer.email().isBlank()) {
                        emailProducer.sendMessage(new EmailMessage(orderId, customer.fullName(), customer.email()));
                    }
                } catch (RuntimeException ex) {
                    log.warn("Không gửi được thông báo cho đơn {}: {}", orderId, ex.getClass().getSimpleName());
                }
            }
        });
    }

    // Nhận sự kiện từ Payment Service: cập nhật đơn hàng đã thanh toán (chống trùng lặp)
    @Transactional
    public void markOrderPaid(PaymentCompletedMessage message) {
        if (message == null || message.orderId() == null) {
            log.warn("Bỏ qua sự kiện thanh toán không có orderId");
            return;
        }
        Order order = repository.findByIdForUpdate(message.orderId()).orElse(null);
        if (order == null) {
            log.warn("Không tìm thấy đơn hàng {} để cập nhật thanh toán", message.orderId());
            return;
        }
        if (message.amount() == null || order.getTotalAmount().compareTo(message.amount()) != 0) {
            log.warn("Bỏ qua sự kiện thanh toán không khớp số tiền đơn {}", order.getId());
            return;
        }
        if (PAYMENT_REFUNDED.equals(message.status())) {
            order.setPaymentStatus(PAYMENT_REFUNDED);
            repository.save(order);
            return;
        }
        if (message.status() != null && !PAYMENT_PAID.equals(message.status())) {
            log.warn("Bỏ qua trạng thái thanh toán không hợp lệ cho đơn {}", order.getId());
            return;
        }
        if (PAYMENT_PAID.equals(order.getPaymentStatus()) || PAYMENT_REFUNDED.equals(order.getPaymentStatus())
                || PAYMENT_REFUND_REQUESTED.equals(order.getPaymentStatus())) {
            log.info("Đơn hàng #{} đã ghi nhận thanh toán trước đó -> bỏ qua Message trùng lặp", order.getId());
            return;
        }
        if (STATUS_CANCELLED.equals(order.getStatus())) {
            log.warn("Đơn hàng #{} đã huỷ nhưng nhận được thanh toán {} -> gửi yêu cầu hoàn tiền",
                    order.getId(), message.transactionCode());
            order.setPaymentStatus(PAYMENT_REFUND_REQUESTED);
            repository.save(order);
            sendCancelledAfterCommit(order.getId());
            return;
        }
        order.setPaymentStatus(PAYMENT_PAID);
        repository.save(order);
        log.info("Đơn hàng #{} đã thanh toán thành công (mã GD: {})", order.getId(), message.transactionCode());
    }

    // Hủy đơn hàng: gửi sự kiện order.cancelled tới Inventory (hoàn kho) và Payment (hoàn tiền nếu đã thanh toán)
    @Transactional
    public OrderDetailResponse cancelOrder(Long id) {
        Order existing = findOrderEntityForUpdate(id);
        String oldStatus = existing.getStatus();
        if (STATUS_CANCELLED.equals(oldStatus)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Đơn hàng #" + id + " đã huỷ trước đó");
        }
        if (!canCancel(oldStatus)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Đơn hàng hiện không thể hủy");
        }

        boolean wasPaid = PAYMENT_PAID.equals(existing.getPaymentStatus());
        existing.setStatus(STATUS_CANCELLED);
        if (wasPaid) {
            existing.setPaymentStatus(PAYMENT_REFUND_REQUESTED);
        }
        Order saved = save(existing);

        sendCancelledAfterCommit(saved.getId());
        log.info("Đã huỷ đơn hàng #{} (trạng thái cũ: {}, đã thanh toán: {})", saved.getId(), oldStatus, wasPaid);
        return toDetailResponse(saved);
    }

    private void sendCancelledAfterCommit(Long orderId) {
        List<OrderCancelledMessage.Item> items = orderItemRepository.findAllByOrder_IdOrderByIdAsc(orderId)
                .stream()
                .map(item -> new OrderCancelledMessage.Item(item.getProductId(), item.getQuantity()))
                .toList();
        OrderCancelledMessage message = new OrderCancelledMessage(orderId, items);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                orderEventProducer.sendOrderCancelled(message);
            }
        });
    }

    @Transactional
    public OrderDetailResponse update(Long id, OrderUpdateRequest request) {
        Order existing = findOrderEntityForUpdate(id);
        String oldStatus = existing.getStatus();
        String newStatus = request.status();

        if (STATUS_DELIVERED.equals(oldStatus) || STATUS_CANCELLED.equals(oldStatus) || STATUS_REJECTED.equals(oldStatus)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Đơn hàng đã kết thúc, không thể chỉnh sửa");
        }
        if (!isAllowedTransition(oldStatus, newStatus)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Không thể chuyển trạng thái đơn hàng từ "
                    + oldStatus + " sang " + newStatus);
        }
        if (!STATUS_DRAFT.equals(oldStatus) && existing.getTotalAmount().compareTo(request.totalAmount()) != 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Không thể thay đổi tổng tiền đơn hàng");
        }

        if (STATUS_CANCELLED.equals(newStatus)) {
            return cancelOrder(id);
        }
        if (STATUS_DELIVERED.equals(newStatus)) {
            if (!PAYMENT_PAID.equals(existing.getPaymentStatus())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Cần xác nhận thanh toán trước khi hoàn thành đơn");
            }
            existing.setStatus(STATUS_COMPLETING);
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    orderEventProducer.sendOrderFulfillment(id);
                }
            });
            return toDetailResponse(save(existing));
        }

        existing.setCustomerName(request.customerName());
        existing.setCustomerPhone(request.customerPhone());
        existing.setShippingAddress(request.shippingAddress());
        existing.setTotalAmount(request.totalAmount());
        existing.setStatus(request.status());
        return toDetailResponse(save(existing));
    }

    @Transactional
    public void delete(Long id) {
        Order entity = findOrderEntityForUpdate(id);
        if (!STATUS_DRAFT.equals(entity.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Chỉ được xóa đơn nháp");
        }
        try {
            repository.delete(entity);
            repository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Không thể xóa đơn còn chi tiết sản phẩm", exception);
        }
    }

    private Order save(Order entity) {
        try {
            return repository.saveAndFlush(entity);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A unique value or relationship conflicts with existing data.", exception);
        }
    }

    private OrderDetailResponse toDetailResponse(Order order) {
        List<OrderItemResponse> items = orderItemRepository.findAllByOrder_IdOrderByIdAsc(order.getId())
                .stream()
                .map(item -> new OrderItemResponse(item.getId(), item.getProductId(), item.getProductName(),
                        item.getQuantity(), item.getUnitPrice()))
                .toList();
        return new OrderDetailResponse(order.getId(), order.getCustomerId(), order.getCustomerName(),
                order.getCustomerPhone(), order.getShippingAddress(), order.getTotalAmount(),
                order.getStatus(), order.getPaymentStatus(), order.getCreatedAt(), items);
    }

    private Order findOrderEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + id));
    }

    private Order findOrderEntityForUpdate(Long id) {
        return repository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng: " + id));
    }

    private boolean isAllowedTransition(String current, String next) {
        if (STATUS_CANCELLED.equals(next)) return canCancel(current);
        if (current.equals(next)) return !STATUS_COMPLETING.equals(current);
        return switch (current) {
            case "CONFIRMED" -> "PROCESSING".equals(next);
            case "PROCESSING" -> "SHIPPED".equals(next);
            case "SHIPPED", STATUS_COMPLETING -> STATUS_DELIVERED.equals(next);
            default -> false;
        };
    }

    private boolean canCancel(String status) {
        return STATUS_PENDING.equals(status) || STATUS_CONFIRMED.equals(status)
                || "PROCESSING".equals(status) || "SHIPPED".equals(status);
    }
}
