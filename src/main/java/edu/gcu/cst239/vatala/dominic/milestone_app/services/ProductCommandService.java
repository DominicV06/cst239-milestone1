
package edu.gcu.cst239.vatala.dominic.milestone_app.services;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import edu.gcu.cst239.vatala.dominic.milestone_app.models.InventoryItem;
import edu.gcu.cst239.vatala.dominic.milestone_app.models.Product;

/**
 * Processes Product Store commands and returns JSON responses.
 * Uses InventoryService without opening sockets or reading console input.
 */
public final class ProductCommandService {

    private final InventoryService inventoryService;
    private final ObjectMapper json = new ObjectMapper();

    /**
     * Creates the command service using an existing inventory service.
     *
     * @param inventoryService service containing the inventory
     */
    public ProductCommandService(InventoryService inventoryService) {
        this.inventoryService = Objects.requireNonNull(
                inventoryService, "Inventory service is required");
    }

    /**
     * Processes one command and returns a JSON response.
     *
     * @param command command received from the client
     * @return JSON array or JSON error response
     */
    public String execute(String command) {

        if (command == null || command.isBlank()) {
            return error("Command is required");
        }

        String line = command.trim();
        String[] parts = line.split("\\s+", 2);

        String verb = parts[0].toUpperCase(Locale.ROOT);
        String argument = parts.length == 2 ? parts[1].trim() : "";

        try {
            return switch (verb) {

                case "ALL" -> argument.isEmpty()
                        ? items(inventoryService.getAllInventoryItems())
                        : error("Usage: ALL");

                case "GET" -> {
                    Integer id = productId(argument);

                    if (id == null) {
                        yield error("Usage: GET positive-id");
                    }

                    InventoryItem item =
                            inventoryService.getInventoryItemByProductId(id);

                    yield items(item == null
                            ? List.of() : List.of(item));
                }

                case "FIND" -> argument.isBlank()
                        ? error("Usage: FIND text")
                        : items(inventoryService.searchProductsByName(argument));

                case "DELETE" -> {
                    Integer id = productId(argument);

                    if (id == null) {
                        yield error("Usage: DELETE positive-id");
                    }

                    inventoryService.removeProductById(id);

                    yield items(inventoryService.getAllInventoryItems());
                }

                case "SORT" -> switch (
                        argument.toUpperCase(Locale.ROOT)) {

                    case "NAME" -> items(
                            inventoryService.getInventoryItemsSortedByName());

                    case "PRICE" -> items(
                            inventoryService.getInventoryItemsSortedByPrice());

                    default -> error(
                            "Usage: SORT NAME or SORT PRICE");
                };

                default -> error("Unknown command: " + parts[0]);
            };

        } catch (RuntimeException exception) {
            return error("Unable to process command");
        }
    }

    /**
     * Converts a command argument into a positive product ID.
     */
    private Integer productId(String argument) {

        if (!argument.matches("[0-9]+")) {
            return null;
        }

        try {
            int id = Integer.parseInt(argument);
            return id > 0 ? id : null;

        } catch (NumberFormatException exception) {
            return null;
        }
    }

    /**
     * Converts inventory items into a JSON array.
     */
    private String items(List<InventoryItem> inventory) {

        ArrayNode array = json.createArrayNode();

        for (InventoryItem item : inventory) {

            Product product = item.getProduct();
            ObjectNode record = array.addObject();

            record.put("id", product.getId());
            record.put("name", product.getName());
            record.put("description", product.getDescription());
            record.put(
                    "dateOfManufacture",
                    product.getDateOfManufacture().toString());
            record.put("price", product.getPrice());
            record.put("category", product.getCategory());
            record.put(
                    "quantityInStock",
                    item.getQuantityInStock());
        }

        return array.toString();
    }

    /**
     * Returns an error message in JSON format.
     */
    private String error(String message) {

        ObjectNode response = json.createObjectNode();
        response.put("error", message);

        return response.toString();
    }
}
