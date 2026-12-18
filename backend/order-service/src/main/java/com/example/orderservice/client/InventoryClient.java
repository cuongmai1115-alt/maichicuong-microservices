package com.example.orderservice.client;

import com.example.orderservice.dto.InventoryResponse;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Component
public class InventoryClient {

    private final RestClient restClient;

    public InventoryClient(RestClient.Builder builder, @Value("${services.inventory.url}") String url,
                           @Value("${services.connect-timeout-ms:3000}") int connectTimeout,
                           @Value("${services.read-timeout-ms:5000}") int readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(connectTimeout));
        factory.setReadTimeout(Duration.ofMillis(readTimeout));
        this.restClient = builder.baseUrl(url).requestFactory(factory).build();
    }

    // Giao tiếp đồng bộ (RestClient): kiểm tra tồn có thể bán từ Inventory Service
    public InventoryResponse getByProductId(Long productId) {
        InventoryResponse inventory = restClient.get()
                .uri("/api/inventory/{productId}", productId)
                .retrieve()
                .body(InventoryResponse.class);
        if (inventory == null || !productId.equals(inventory.productId())
                || inventory.availableQuantity() == null || inventory.availableQuantity() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Inventory Service trả dữ liệu không hợp lệ");
        }
        return inventory;
    }
}
