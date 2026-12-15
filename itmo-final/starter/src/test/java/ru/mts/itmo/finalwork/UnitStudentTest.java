package ru.mts.itmo.finalwork;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

@Tag("assignment")
@Tag("unit")
class UnitStudentTest {
    @Test
    @DisplayName("UT01: Цена одной единицы")
    void UT01_oneItemPrice() {
        assertEquals(1000, OrderService.totalRub(1));
    }

    @Test
    @Tag("smoke")
    @DisplayName("UT02: Суммы рядом с границей скидки и выше неё")
    void UT02_discountBoundary() {
        assertEquals(2000, OrderService.totalRub(2));
        assertEquals(2700, OrderService.totalRub(3));
        assertEquals(3600, OrderService.totalRub(4));
        assertEquals(4500, OrderService.totalRub(5));
    }

    @Test
    @DisplayName("UT03: При количестве 0 репозиторий не вызывается")
    void UT03_invalidQuantityDoesNotWrite() {
        var repository = mock(OrderRepository.class);
        var service = new OrderService(repository);

        assertThrows(IllegalArgumentException.class, () -> service.create("alice", "Книга", 0));
        verifyNoInteractions(repository);
    }
}
