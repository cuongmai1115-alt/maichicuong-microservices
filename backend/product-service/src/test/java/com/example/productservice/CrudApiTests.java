package com.example.productservice;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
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
        String tag = "labd-" + UUID.randomUUID();
        String categoryJson = "{\"name\":\"Category " + tag + "\",\"description\":\"Initial\"}";
        String brandJson = "{\"name\":\"Brand " + tag + "\",\"description\":\"Initial\"}";
        long categoryId = create("/api/categories", categoryJson);
        long brandId = create("/api/brands", brandJson);
        String productJson = """
                {"sku":"%s","name":"Cà phê sữa","price":12500.25,"quantity":10,
                 "category":{"id":%d},"brand":{"id":%d}}
                """.formatted(tag, categoryId, brandId);
        long productId = create("/api/products", productJson);
        String imageJson = """
                {"product":{"id":%d},"imageUrl":"https://example.com/initial.jpg"}
                """.formatted(productId);
        long imageId = create("/api/product-images", imageJson);

        check("POST", "/api/categories", categoryJson, 409);
        check("POST", "/api/products", productJson, 409);
        check("POST", "/api/categories", "{\"name\":\"   \"}", 400);
        check("POST", "/api/brands", "{\"name\":\"\"}", 400);
        check("POST", "/api/products", productJson.replace("\"quantity\":10", "\"quantity\":-1"), 400);
        check("POST", "/api/products", productJson.replace("12500.25", "12500.251"), 400);
        check("POST", "/api/products", productJson.replace("\"category\":{\"id\":" + categoryId + "}", "\"category\":{}"), 400);
        check("POST", "/api/products", productJson.replace("\"category\":{\"id\":" + categoryId + "}",
                "\"category\":{\"id\":9223372036854775807}"), 404);
        check("POST", "/api/product-images", imageJson.replace("https://example.com/initial.jpg", ""), 400);
        check("GET", "/api/products/not-a-number", null, 400);
        check("POST", "/api/categories", "{", 400);
        check("DELETE", "/api/categories/" + categoryId, null, 409);
        check("DELETE", "/api/products/" + productId, null, 409);

        String updatedCategory = categoryJson.replace("Initial", "Updated");
        assertEquals("Updated", exercise("/api/categories", categoryId, updatedCategory).path("description").asString());
        String updatedBrand = brandJson.replace("Initial", "Updated");
        assertEquals("Updated", exercise("/api/brands", brandId, updatedBrand).path("description").asString());
        String updatedProduct = productJson.replace("12500.25", "12789.55").replace("Cà phê sữa", "Cà phê đậm vị");
        JsonNode result = exercise("/api/products", productId, updatedProduct);
        assertEquals("Cà phê đậm vị", result.path("name").asString());
        assertMoney("12789.55", result.path("price"));
        assertEquals(categoryId, result.path("category").path("id").asLong());
        assertEquals(brandId, result.path("brand").path("id").asLong());
        String updatedImage = imageJson.replace("initial.jpg", "updated.jpg");
        JsonNode image = exercise("/api/product-images", imageId, updatedImage);
        assertEquals("https://example.com/updated.jpg", image.path("imageUrl").asString());
        assertEquals(productId, image.path("product").path("id").asLong());
        assertEquals(categoryId, image.path("product").path("category").path("id").asLong());

        deleteAndCheck("/api/product-images", imageId, updatedImage);
        deleteAndCheck("/api/products", productId, updatedProduct);
        deleteAndCheck("/api/brands", brandId, updatedBrand);
        deleteAndCheck("/api/categories", categoryId, updatedCategory);
    }
}
