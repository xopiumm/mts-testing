package ru.mts.itmo.finalwork;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@Tag("assignment")
@Tag("ui")
class UiStudentTest {
    @Test
    @Tag("smoke")
    @DisplayName("UI01: Создание, просмотр и отмена заказа в браузере")
    void UI01_createAndCancelInBrowser() throws Exception {
        try (var t = new TestSupport()) {
            var page = t.page();
            page.getByLabel("Название заказа").fill("Книга для UI");
            page.getByLabel("Количество").fill("3");
            page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Создать заказ")).click();
            assertThat(page.getByRole(AriaRole.ALERT)).hasText("Заказ создан");

            var row = page.getByRole(AriaRole.ROW).filter(new Locator.FilterOptions().setHasText("Книга для UI"));
            assertThat(row.getByRole(AriaRole.CELL).nth(1)).hasText("3");
            assertThat(row.getByRole(AriaRole.CELL).nth(2)).hasText("2700");
            assertThat(row.getByRole(AriaRole.CELL).nth(3)).hasText("NEW");

            row.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Подробнее")).click();
            assertThat(page.getByLabel("Детали заказа")).containsText("Книга для UI");
            var details = App.JSON.readValue(page.getByLabel("Детали заказа").textContent(), Order.class);
            assertEquals(row.getAttribute("data-id"), details.id());
            assertEquals(2700, details.totalRub());
            assertEquals("NEW", details.status());

            var cancel = row.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Отменить"));
            cancel.click();
            assertThat(page.getByRole(AriaRole.ALERT)).hasText("Заказ отменён");
            assertThat(row.getByRole(AriaRole.CELL,
                new Locator.GetByRoleOptions().setName("CANCELLED").setExact(true))).isVisible();
            assertThat(cancel).isDisabled();
        }
    }

    @Test
    @DisplayName("UI02: Пустое название показывает ошибку сервера без новой строки")
    void UI02_showServerValidationError() throws Exception {
        try (var t = new TestSupport()) {
            var page = t.page();
            page.getByLabel("Название заказа").fill("");
            page.getByLabel("Количество").fill("1");
            var response = page.waitForResponse(
                r -> r.url().equals(t.app.baseUrl() + "/api/orders") && r.request().method().equals("POST"),
                () -> page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Создать заказ")).click()
            );
            assertEquals(400, response.status());
            var error = App.JSON.readTree(response.text());
            assertEquals("VALIDATION", error.path("code").asText());
            String message = error.path("message").asText();
            assertFalse(message.isBlank());
            assertThat(page.getByRole(AriaRole.ALERT)).hasText(message);
            assertThat(page.locator("#orders tr")).hasCount(0);
        }
    }
}
