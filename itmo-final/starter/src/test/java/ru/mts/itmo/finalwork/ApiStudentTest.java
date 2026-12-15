package ru.mts.itmo.finalwork;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Tag("assignment")
@Tag("api")
class ApiStudentTest {
    @Test
    @DisplayName("API01: Заказ создаётся и читается владельцем")
    void API01_createOrderOverHttp() throws Exception {
        try (var t = new TestSupport()) {
            var response = t.request("POST", "/api/orders", "alice", """
                {"title":"  Книга  ","quantity":3}
                """);

            assertEquals(201, response.statusCode());
            var order = assertDoesNotThrow(() -> App.JSON.readValue(response.body(), Order.class));
            assertEquals(UUID.fromString(order.id()).toString(), order.id());
            assertEquals(new Order(order.id(), "alice", "Книга", 3, 2700, "NEW"), order);

            var read = t.request("GET", "/api/orders/" + order.id(), "alice", null);
            assertEquals(200, read.statusCode());
            assertEquals(App.JSON.readTree(response.body()), App.JSON.readTree(read.body()));
        }
    }

    @Test
    @DisplayName("API02: Количество 6 отклоняется без создания заказа")
    void API02_invalidQuantityIsRejected() throws Exception {
        try (var t = new TestSupport()) {
            var response = t.request("POST", "/api/orders", "alice", """
                {"title":"Книга","quantity":6}
                """);

            assertEquals(400, response.statusCode());
            assertEquals("VALIDATION", App.JSON.readTree(response.body()).path("code").asText());
            try (var connection = t.app.database().connection();
                 var statement = connection.prepareStatement("SELECT COUNT(*) FROM orders");
                 var rows = statement.executeQuery()) {
                assertTrue(rows.next());
                assertEquals(0, rows.getInt(1));
            }
        }
    }

    @Test
    @Tag("smoke")
    @DisplayName("API03: Другой пользователь не получает чужой заказ")
    void API03_anotherUserCannotRead() throws Exception {
        try (var t = new TestSupport()) {
            var created = t.request("POST", "/api/orders", "alice", """
                {"title":"Заказ Алисы","quantity":1}
                """);
            assertEquals(201, created.statusCode());
            var order = App.JSON.readValue(created.body(), Order.class);

            var response = t.request("GET", "/api/orders/" + order.id(), "bob", null);

            assertEquals(403, response.statusCode());
            var error = App.JSON.readTree(response.body());
            assertEquals("FORBIDDEN", error.path("code").asText());
            assertTrue(error.path("message").isTextual());
            assertEquals(2, error.size());
            assertFalse(response.body().contains(order.title()));
        }
    }
}
