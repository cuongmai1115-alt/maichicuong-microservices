package com.example.paymentservice.service;

import com.example.paymentservice.client.OrderClient;
import com.example.paymentservice.dto.OrderCancelledMessage;
import com.example.paymentservice.dto.OrderSummaryResponse;
import com.example.paymentservice.dto.PageResponse;
import com.example.paymentservice.dto.PaymentCompletedMessage;
import com.example.paymentservice.dto.PaymentRequest;
import com.example.paymentservice.dto.PaymentResponse;
import com.example.paymentservice.dto.PaymentUpdateRequest;
import com.example.paymentservice.entity.Payment;
import com.example.paymentservice.entity.PaymentMethod;
import com.example.paymentservice.entity.PaymentStatus;
import com.example.paymentservice.messaging.PaymentEventProducer;
import com.example.paymentservice.repository.PaymentRepository;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private static final DateTimeFormatter CODE_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final PaymentRepository repository;
    private final OrderClient orderClient;
    private final PaymentEventProducer eventProducer;

    public PaymentService(PaymentRepository repository, OrderClient orderClient, PaymentEventProducer eventProducer) {
        this.repository = repository;
        this.orderClient = orderClient;
        this.eventProducer = eventProducer;
    }

    public PageResponse<PaymentResponse> search(Long orderId, PaymentStatus status, PaymentMethod method,
                                                String keyword, int page, int size) {
        String cleanKeyword = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "id"));
        return PageResponse.of(repository.search(orderId, status, method, cleanKeyword, pageable).map(this::toResponse));
    }

    public PaymentResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    public List<PaymentResponse> getByOrder(Long orderId) {
        return repository.findAllByOrderIdOrderByIdDesc(orderId).stream().map(this::toResponse).toList();
    }

    // Giao tiếp đồng bộ (RestClient): kiểm tra đơn hàng và số tiền từ Order Service trước khi tạo giao dịch
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public PaymentResponse create(PaymentRequest request) {
        OrderSummaryResponse order = orderClient.getById(request.orderId());
        checkOrderPayable(order);
        if (request.amount().compareTo(order.totalAmount()) != 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Số tiền thanh toán (" + request.amount() + ") không khớp tổng tiền đơn hàng (" + order.totalAmount() + ")");
        }

        if (repository.existsByOrderIdAndStatusIn(request.orderId(), List.of(PaymentStatus.PENDING, PaymentStatus.PAID))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Đơn hàng " + request.orderId() + " đã có giao dịch đang chờ hoặc đã thanh toán");
        }
        Payment payment = new Payment();
        payment.setOrderId(request.orderId());
        payment.setAmount(request.amount());
        payment.setMethod(request.method());
        payment.setNote(trimToNull(request.note()));
        payment.setStatus(PaymentStatus.PENDING);
        payment.setTransactionCode(newTransactionCode());
        Payment saved = repository.saveAndFlush(payment);
        log.info("Tạo giao dịch {} cho đơn {} - {} {}", saved.getTransactionCode(), saved.getOrderId(),
                saved.getAmount(), saved.getMethod());
        return toResponse(saved);
    }

    @Transactional
    public PaymentResponse update(Long id, PaymentUpdateRequest request) {
        Payment payment = findEntityForUpdate(id);
        requireStatus(payment, PaymentStatus.PENDING, "sửa");
        payment.setMethod(request.method());
        payment.setNote(trimToNull(request.note()));
        return toResponse(repository.saveAndFlush(payment));
    }

    // Xác nhận đã nhận tiền -> gửi sự kiện payment.completed qua RabbitMQ để Order Service cập nhật
    @Transactional
    public PaymentResponse confirm(Long id) {
        Payment payment = findEntityForUpdate(id);
        requireStatus(payment, PaymentStatus.PENDING, "xác nhận");
        OrderSummaryResponse order = orderClient.getById(payment.getOrderId());
        checkOrderPayable(order);
        if (payment.getMethod() == PaymentMethod.COD && !"SHIPPED".equals(order.status()) && !"DELIVERED".equals(order.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Chỉ xác nhận thu tiền COD khi đơn đang giao");
        }
        if (payment.getAmount().compareTo(order.totalAmount()) != 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Số tiền giao dịch không khớp tổng tiền đơn hàng");
        }
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(LocalDateTime.now());
        Payment saved = repository.saveAndFlush(payment);
        log.info("Giao dịch {} đã thanh toán", saved.getTransactionCode());

        PaymentCompletedMessage message = new PaymentCompletedMessage(
                saved.getOrderId(), saved.getId(), saved.getTransactionCode(),
                saved.getAmount(), saved.getMethod().name(), "PAID"
        );
        sendPaymentCompletedAfterCommit(message);
        return toResponse(saved);
    }

    private void sendPaymentCompletedAfterCommit(PaymentCompletedMessage message) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                eventProducer.sendPaymentCompleted(message);
            }
        });
    }

    @Transactional
    public PaymentResponse markFailed(Long id) {
        Payment payment = findEntityForUpdate(id);
        requireStatus(payment, PaymentStatus.PENDING, "đánh dấu thất bại");
        payment.setStatus(PaymentStatus.FAILED);
        log.warn("Giao dịch {} thanh toán thất bại", payment.getTransactionCode());
        return toResponse(repository.saveAndFlush(payment));
    }

    @Transactional
    public PaymentResponse refund(Long id) {
        Payment payment = findEntityForUpdate(id);
        requireStatus(payment, PaymentStatus.PAID, "hoàn tiền");
        if (!"CANCELLED".equals(orderClient.getById(payment.getOrderId()).status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Chỉ hoàn tiền trong quy trình hủy đơn");
        }
        return toResponse(refundPayment(payment));
    }

    // RabbitMQ Consumer: tự động hoàn tiền khi nhận sự kiện order.cancelled (chống trùng lặp theo orderId)
    @Transactional
    public void refundByCancelledOrder(OrderCancelledMessage message) {
        if (message == null || message.orderId() == null) {
            log.warn("Message OrderCancelled không hợp lệ -> bỏ qua hoàn tiền");
            return;
        }
        Long orderId = message.orderId();

        // Khóa giao dịch trước khi đọc trạng thái để đồng bộ với thao tác xác nhận thu tiền.
        for (Payment payment : repository.findActiveByOrderIdForUpdate(orderId, List.of(PaymentStatus.PENDING, PaymentStatus.PAID))) {
            if (payment.getStatus() == PaymentStatus.PAID) {
                payment.setNote(appendNote(payment.getNote(), "Tự động hoàn tiền do hủy đơn #" + orderId));
                refundPayment(payment);
            } else {
                payment.setStatus(PaymentStatus.FAILED);
                payment.setNote(appendNote(payment.getNote(), "Đơn hàng #" + orderId + " đã bị hủy"));
                repository.saveAndFlush(payment);
            }
        }
    }

    // Chỉ xóa được giao dịch chưa phát sinh tiền (PENDING hoặc FAILED)
    @Transactional
    public void delete(Long id) {
        Payment payment = findEntityForUpdate(id);
        if (payment.getStatus() == PaymentStatus.PAID || payment.getStatus() == PaymentStatus.REFUNDED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Không thể xóa giao dịch đã thanh toán hoặc đã hoàn tiền");
        }
        repository.delete(payment);
    }

    private void requireStatus(Payment payment, PaymentStatus expected, String action) {
        if (payment.getStatus() != expected) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Không thể " + action + " giao dịch đang ở trạng thái " + payment.getStatus());
        }
    }

    private void checkOrderPayable(OrderSummaryResponse order) {
        if (!List.of("CONFIRMED", "PROCESSING", "SHIPPED", "DELIVERED").contains(order.status())
                || List.of("PAID", "REFUND_REQUESTED", "REFUNDED").contains(
                        order.paymentStatus() == null ? "UNPAID" : order.paymentStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Trạng thái hiện tại của đơn chưa cho phép thanh toán");
        }
    }

    private Payment refundPayment(Payment payment) {
        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setRefundedAt(LocalDateTime.now());
        Payment saved = repository.saveAndFlush(payment);
        sendRefundedAfterCommit(saved);
        return saved;
    }

    private Payment findEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy giao dịch: " + id));
    }

    private Payment findEntityForUpdate(Long id) {
        return repository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy giao dịch: " + id));
    }

    private void sendRefundedAfterCommit(Payment payment) {
        PaymentCompletedMessage message = new PaymentCompletedMessage(payment.getOrderId(), payment.getId(),
                payment.getTransactionCode(), payment.getAmount(), payment.getMethod().name(), "REFUNDED");
        sendPaymentCompletedAfterCommit(message);
    }

    private String newTransactionCode() {
        return "PAY" + LocalDateTime.now().format(CODE_TIME) + ThreadLocalRandom.current().nextInt(1000, 10000);
    }

    private String trimToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private String appendNote(String existing, String addition) {
        if (existing == null || existing.isBlank()) {
            return addition;
        }
        String combined = existing + " | " + addition;
        return combined.length() > 500 ? combined.substring(0, 500) : combined;
    }

    private PaymentResponse toResponse(Payment p) {
        return new PaymentResponse(p.getId(), p.getOrderId(), p.getAmount(), p.getMethod(), p.getStatus(),
                p.getTransactionCode(), p.getNote(), p.getCreatedAt(), p.getPaidAt(), p.getRefundedAt());
    }
}
