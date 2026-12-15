package ru.mts.itmo.finalwork;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Tag("assignment")
@Tag("db")
class DbStudentTest {
    @Test
    @DisplayName("DB01: H2 хранит поля заказа и статус после отмены")
    void DB01_savedOrderHasExpectedColumns() throws Exception {
        try (var t = new TestSupport()) {
            var created = t.request("POST", "/api/orders", "alice", """
                {"title":"  Книга  ","quantity":3}
                """);
            assertEquals(201, created.statusCode());
            String id = App.JSON.readTree(created.body()).path("id").asText();

            try (var connection = t.app.database().connection();
                 var select = connection.prepareStatement(
                     "SELECT owner, title, quantity, total_rub, status FROM orders WHERE id = ?")) {
                select.setString(1, id);
                try (var rows = select.executeQuery()) {
                    assertTrue(rows.next());
                    assertEquals("alice", rows.getString("owner"));
                    assertEquals("Книга", rows.getString("title"));
                    assertEquals(3, rows.getInt("quantity"));
                    assertEquals(2700, rows.getInt("total_rub"));
                    assertEquals("NEW", rows.getString("status"));
                    assertFalse(rows.next());
                }

                var cancelled = t.request("POST", "/api/orders/" + id + "/cancel", "alice", null);
                assertEquals(200, cancelled.statusCode());
                assertEquals("CANCELLED", App.JSON.readTree(cancelled.body()).path("status").asText());
                try (var rows = select.executeQuery()) {
                    assertTrue(rows.next());
                    assertEquals("CANCELLED", rows.getString("status"));
                }
            }
        }
    }

    @Test
    @DisplayName("DB02: H2 отклоняет неверные количество, статус и повтор ID")
    void DB02_databaseRejectsInvalidQuantity() throws Exception {
        String id = UUID.randomUUID().toString();
        try (var t = new TestSupport();
             var connection = t.app.database().connection();
             var insert = connection.prepareStatement("""
                 INSERT INTO orders (id, owner, title, quantity, total_rub, status)
                 VALUES (?, 'alice', 'Книга', ?, 1000, ?)
                 """);
             var select = connection.prepareStatement("SELECT COUNT(*) FROM orders WHERE id = ?")) {
            insert.setString(1, id);
            insert.setInt(2, 0);
            insert.setString(3, "NEW");
            assertEquals("23513", assertThrows(SQLException.class, insert::executeUpdate).getSQLState());

            select.setString(1, id);
            try (var rows = select.executeQuery()) {
                assertTrue(rows.next());
                assertEquals(0, rows.getInt(1));
            }

            insert.setInt(2, 6);
            assertEquals("23513", assertThrows(SQLException.class, insert::executeUpdate).getSQLState());
            insert.setInt(2, 1);
            insert.setString(3, "OTHER");
            assertEquals("23513", assertThrows(SQLException.class, insert::executeUpdate).getSQLState());
            insert.setString(3, "NEW");
            assertEquals(1, insert.executeUpdate());
            assertEquals("23505", assertThrows(SQLException.class, insert::executeUpdate).getSQLState());
        }
    }
}
