package com.example.orderservice.client;

import com.example.orderservice.dto.CustomerResponse;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Component
public class CustomerClient {

    private final RestClient restClient;

    public CustomerClient(RestClient.Builder builder, @Value("${services.customer.url}") String url,
                          @Value("${services.connect-timeout-ms:3000}") int connectTimeout,
                          @Value("${services.read-timeout-ms:5000}") int readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(connectTimeout));
        factory.setReadTimeout(Duration.ofMillis(readTimeout));
        this.restClient = builder.baseUrl(url).requestFactory(factory).build();
    }

    // Giao tiếp đồng bộ (RestClient): lấy thông tin khách hàng và sổ địa chỉ từ Customer Service
    public CustomerResponse getById(Long id) {
        CustomerResponse customer = restClient.get()
                .uri("/api/customers/{id}", id)
                .retrieve()
                .body(CustomerResponse.class);
        if (customer == null || !id.equals(customer.id()) || customer.fullName() == null
                || customer.phone() == null || customer.active() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Customer Service trả dữ liệu không hợp lệ");
        }
        return customer;
    }
}
