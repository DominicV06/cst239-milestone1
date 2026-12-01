
package edu.gcu.cst239.vatala.dominic.milestone_app.services;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import edu.gcu.cst239.vatala.dominic.milestone_app.models.InventoryItem;
import edu.gcu.cst239.vatala.dominic.milestone_app.models.Product;

/**
 * Tests ProductCommandService without opening network connections.
 * Each test uses a controlled in-memory inventory.
 */
class ProductCommandServiceTest {

    private final ObjectMapper mapper = new ObjectMapper();

    private Product createProduct(
            int id, String name, double price) {

        return Product.builder()
                .id(id)
                .name(name)
                .description("Product used for command testing")
                .dateOfManufacture(LocalDate.of(2026, 3, 15))
                .price(price)
                .category("peripherals")
                .build();
    }

    private InventoryService createInventory() {

        return new InventoryManager(List.of(
                new InventoryItem(
                        createProduct(901, "Keyboard", 79.99), 5),
                new InventoryItem(
                        createProduct(902, "Mouse", 29.99), 8),
                new InventoryItem(
                        createProduct(903, "Headset", 49.99), 3)
        ));
    }

    @Test
    void allReturnsEveryInventoryItem() throws Exception {

        ProductCommandService service =
                new ProductCommandService(createInventory());

        JsonNode result = mapper.readTree(service.execute("ALL"));

        assertTrue(result.isArray());
        assertEquals(3, result.size());
        assertEquals(901, result.get(0).get("id").asInt());
        assertEquals(5,
                result.get(0).get("quantityInStock").asInt());
    }

    @Test
    void getReturnsRequestedProduct() throws Exception {

        ProductCommandService service =
                new ProductCommandService(createInventory());

        JsonNode result = mapper.readTree(
                service.execute("GET 902"));

        assertTrue(result.isArray());
        assertEquals(1, result.size());
        assertEquals("Mouse",
                result.get(0).get("name").asText());
    }

    @Test
    void getMissingProductReturnsEmptyArray() throws Exception {

        ProductCommandService service =
                new ProductCommandService(createInventory());

        JsonNode result = mapper.readTree(
                service.execute("GET 999"));

        assertTrue(result.isArray());
        assertEquals(0, result.size());
    }

    @Test
    void findIgnoresUppercaseAndLowercase() throws Exception {

        ProductCommandService service =
                new ProductCommandService(createInventory());

        JsonNode result = mapper.readTree(
                service.execute("FIND keyBOARD"));

        assertTrue(result.isArray());
        assertEquals(1, result.size());
        assertEquals(901,
                result.get(0).get("id").asInt());
    }

    @Test
    void deleteRemovesProduct() throws Exception {

        InventoryService inventory = createInventory();

        ProductCommandService service =
                new ProductCommandService(inventory);

        JsonNode result = mapper.readTree(
                service.execute("DELETE 902"));

        assertEquals(2, result.size());
        assertNull(
                inventory.getInventoryItemByProductId(902));
    }

    @Test
    void sortNameReturnsAlphabeticalOrder() throws Exception {

        ProductCommandService service =
                new ProductCommandService(createInventory());

        JsonNode result = mapper.readTree(
                service.execute("SORT NAME"));

        assertEquals("Headset",
                result.get(0).get("name").asText());
        assertEquals("Keyboard",
                result.get(1).get("name").asText());
        assertEquals("Mouse",
                result.get(2).get("name").asText());
    }

    @Test
    void sortPriceReturnsAscendingOrder() throws Exception {

        ProductCommandService service =
                new ProductCommandService(createInventory());

        JsonNode result = mapper.readTree(
                service.execute("SORT PRICE"));

        assertEquals(29.99,
                result.get(0).get("price").asDouble(), 0.001);
        assertEquals(49.99,
                result.get(1).get("price").asDouble(), 0.001);
        assertEquals(79.99,
                result.get(2).get("price").asDouble(), 0.001);
    }

    @Test
    void unknownCommandReturnsJsonError() throws Exception {

        ProductCommandService service =
                new ProductCommandService(createInventory());

        JsonNode result = mapper.readTree(
                service.execute("UNKNOWN"));

        assertTrue(result.isObject());
        assertTrue(result.has("error"));
    }

    @Test
    void malformedCommandReturnsJsonError() throws Exception {

        ProductCommandService service =
                new ProductCommandService(createInventory());

        JsonNode result = mapper.readTree(
                service.execute("GET abc"));

        assertTrue(result.isObject());
        assertTrue(result.has("error"));
    }

    @Test
    void blankCommandReturnsJsonError() throws Exception {

        ProductCommandService service =
                new ProductCommandService(createInventory());

        JsonNode result = mapper.readTree(
                service.execute("  "));

        assertTrue(result.isObject());
        assertTrue(result.has("error"));
    }
}
