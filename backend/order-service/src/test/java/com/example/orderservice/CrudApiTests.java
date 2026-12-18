package com.example.orderservice;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CrudApiTests {

    @Value("${local.server.port}")
    private int port;

    private final HttpClient client = HttpClient.newHttpClient();
    private final JsonMapper mapper = JsonMapper.builder().build();
    private final List<String> createdPaths = new ArrayList<>();
    private int requests;

    private HttpResponse<String> send(String method, String path, String json) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .method(method, json == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                .build();
        requests++;
        return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private JsonNode check(String method, String path, String json, int status) throws Exception {
        HttpResponse<String> response = send(method, path, json);
        assertEquals(status, response.statusCode(), method + " " + path + ": " + response.body());
        return response.body().isBlank() ? null : mapper.readTree(response.body());
    }

    private long create(String path, String json) throws Exception {
        HttpResponse<String> response = send("POST", path, json);
        assertEquals(201, response.statusCode(), response.body());
        long id = mapper.readTree(response.body()).path("id").asLong();
        assertTrue(id > 0);
        createdPaths.add(path + "/" + id);
        assertEquals(path + "/" + id, response.headers().firstValue("Location").orElseThrow());
        return id;
    }

    private JsonNode exercise(String path, long id, String updatedJson) throws Exception {
        JsonNode list = check("GET", path, null, 200);
        assertTrue(list.isArray());
        boolean found = false;
        for (JsonNode row : list) {
            if (row.path("id").asLong() == id) found = true;
        }
        assertTrue(found, "Created resource must appear in the list");
        assertEquals(id, check("GET", path + "/" + id, null, 200).path("id").asLong());
        assertEquals(id, check("PUT", path + "/" + id, updatedJson, 200).path("id").asLong());
        return check("GET", path + "/" + id, null, 200);
    }

    private void deleteAndCheck(String path, long id, String body) throws Exception {
        check("DELETE", path + "/" + id, null, 204);
        check("GET", path + "/" + id, null, 404);
        check("PUT", path + "/" + id, body, 404);
        check("DELETE", path + "/" + id, null, 404);
    }

    private void assertMoney(String expected, JsonNode node) {
        assertEquals(0, new BigDecimal(expected).compareTo(new BigDecimal(node.asString())));
    }

    @AfterEach
    void removeOnlyTestData() throws Exception {
        for (int index = createdPaths.size() - 1; index >= 0; index--) {
            HttpResponse<String> response = send("DELETE", createdPaths.get(index), null);
            assertTrue(response.statusCode() == 204 || response.statusCode() == 404,
                    "Test cleanup failed: " + response.body());
        }
        System.out.println("HTTP requests checked: " + requests);
    }

    @Test
    void crudValidatesInputAndKeepsForeignKeysAndMoney() throws Exception {
        String orderJson = """
                {"customerName":"Khách hàng kiểm thử","customerPhone":"0901234567",
                 "shippingAddress":"Thành phố Hồ Chí Minh","totalAmount":25000.50,"status":"PENDING"}
                """;
        long orderId = create("/api/orders", orderJson);
        String createdAt = check("GET", "/api/orders/" + orderId, null, 200).path("createdAt").asString();
        String itemJson = """
                {"orderId":%d,"productId":123456789,"productName":"Cà phê sữa",
                 "quantity":2,"unitPrice":12500.25}
                """.formatted(orderId);
        long itemId = create("/api/order-items", itemJson);
        String cartJson = "{\"customerId\":123456789}";
        long cartId = create("/api/carts", cartJson);
        String cartItemJson = """
                {"cartId":%d,"productId":123456789,"quantity":1,"unitPrice":12500.25}
                """.formatted(cartId);
        long cartItemId = create("/api/cart-items", cartItemJson);

        check("POST", "/api/orders", orderJson.replace("Khách hàng kiểm thử", "   "), 400);
        check("POST", "/api/orders", orderJson.replace("25000.50", "-1.00"), 400);
        check("POST", "/api/order-items", itemJson.replace("\"quantity\":2", "\"quantity\":0"), 400);
        check("POST", "/api/order-items", itemJson.replace("\"productId\":123456789", "\"productId\":-1"), 400);
        check("POST", "/api/order-items", itemJson.replace("\"orderId\":" + orderId, "\"orderId\":null"), 400);
        check("POST", "/api/order-items", itemJson.replace("\"orderId\":" + orderId, "\"orderId\":9223372036854775807"), 404);
        check("POST", "/api/carts", "{\"customerId\":0}", 400);
        check("POST", "/api/cart-items", cartItemJson, 409);
        check("POST", "/api/cart-items", cartItemJson.replace("12500.25", "12500.251"), 400);
        check("GET", "/api/orders/not-a-number", null, 400);
        check("POST", "/api/orders", "{", 400);
        check("DELETE", "/api/orders/" + orderId, null, 409);
        check("DELETE", "/api/carts/" + cartId, null, 409);

        check("PUT", "/api/orders/" + orderId, orderJson.replace("PENDING", "CONFIRMED"), 409);
        String updatedOrder = orderJson.replace("PENDING", "DRAFT").replace("25000.50", "26000.50");
        JsonNode result = exercise("/api/orders", orderId, updatedOrder);
        assertEquals("Khách hàng kiểm thử", result.path("customerName").asString());
        assertEquals("Thành phố Hồ Chí Minh", result.path("shippingAddress").asString());
        assertEquals("DRAFT", result.path("status").asString());
        assertEquals(createdAt, result.path("createdAt").asString());
        assertMoney("26000.50", result.path("totalAmount"));
        String updatedItem = itemJson.replace("12500.25", "13000.25");
        JsonNode item = exercise("/api/order-items", itemId, updatedItem);
        assertEquals("Cà phê sữa", item.path("productName").asString());
        assertEquals(orderId, item.path("orderId").asLong());
        assertMoney("13000.25", item.path("unitPrice"));
        String updatedCart = "{\"customerId\":987654321}";
        assertEquals(987654321L, exercise("/api/carts", cartId, updatedCart).path("customerId").asLong());
        String updatedCartItem = cartItemJson.replace("\"quantity\":1", "\"quantity\":3");
        JsonNode cartItem = exercise("/api/cart-items", cartItemId, updatedCartItem);
        assertEquals(3, cartItem.path("quantity").asInt());
        assertEquals(cartId, cartItem.path("cartId").asLong());

        deleteAndCheck("/api/order-items", itemId, updatedItem);
        deleteAndCheck("/api/cart-items", cartItemId, updatedCartItem);
        deleteAndCheck("/api/carts", cartId, updatedCart);
        deleteAndCheck("/api/orders", orderId, updatedOrder);
    }
}
