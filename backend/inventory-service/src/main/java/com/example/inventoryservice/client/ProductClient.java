package com.example.inventoryservice.client;

import com.example.inventoryservice.dto.ProductResponse;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ProductClient {

    private final RestClient restClient;

    public ProductClient(RestClient.Builder builder, @Value("${services.product.url}") String url,
                         @Value("${services.connect-timeout-ms:3000}") int connectTimeout,
                         @Value("${services.read-timeout-ms:5000}") int readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(connectTimeout));
        factory.setReadTimeout(Duration.ofMillis(readTimeout));
        this.restClient = builder.baseUrl(url).requestFactory(factory).build();
    }

    // Giao tiếp đồng bộ (RestClient): kiểm tra sản phẩm tồn tại bên Product Service
    public ProductResponse getById(Long id) {
        ProductResponse product = restClient.get()
                .uri("/api/products/{id}", id)
                .retrieve()
                .body(ProductResponse.class);
        if (product == null || !id.equals(product.id()) || product.name() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Product Service trả dữ liệu không hợp lệ");
        }
        return product;
    }
}
