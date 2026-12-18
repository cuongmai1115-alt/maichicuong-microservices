package com.example.paymentservice.client;

import com.example.paymentservice.dto.OrderSummaryResponse;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Component
public class OrderClient {

    private final RestClient restClient;

    public OrderClient(RestClient.Builder builder, @Value("${services.order.url}") String url,
                       @Value("${services.connect-timeout-ms:3000}") int connectTimeout,
                       @Value("${services.read-timeout-ms:5000}") int readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(connectTimeout));
        factory.setReadTimeout(Duration.ofMillis(readTimeout));
        this.restClient = builder.baseUrl(url).requestFactory(factory).build();
    }

    // Giao tiếp đồng bộ (RestClient): kiểm tra trạng thái đơn và số tiền cần thanh toán từ Order Service
    public OrderSummaryResponse getById(Long id) {
        OrderSummaryResponse order = restClient.get()
                .uri("/api/orders/{id}", id)
                .retrieve()
                .body(OrderSummaryResponse.class);
        if (order == null || !id.equals(order.id()) || order.status() == null || order.totalAmount() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Order Service trả dữ liệu không hợp lệ");
        }
        return order;
    }
}
