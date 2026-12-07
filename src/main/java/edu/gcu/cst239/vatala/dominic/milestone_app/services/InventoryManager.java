
package edu.gcu.cst239.vatala.dominic.milestone_app.services;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import edu.gcu.cst239.vatala.dominic.milestone_app.models.InventoryItem;
import edu.gcu.cst239.vatala.dominic.milestone_app.models.Product;

/**
 * Manages the shared Product Store inventory.
 * Inventory operations are synchronized so multiple
 * client threads can access the same inventory safely.
 *
 * @author Dominic Vatala
 * @version 2.0
 */
public class InventoryManager implements InventoryService {

    private final List<InventoryItem> inventory;

    /**
     * Creates the inventory using the existing JSON files.
     */
    public InventoryManager() {
        try {
            FileService fileService = new FileService();

            inventory = new ArrayList<>();

            for (InventoryItem item :
                    fileService.loadInventoryItems(10)) {
                inventory.add(copyItem(item));
            }

            System.out.println(
                    "Loaded " + inventory.size()
                    + " products from JSON.");

        } catch (java.io.IOException exception) {
            throw new IllegalStateException(
                    "Unable to load product data from JSON.",
                    exception);
        }
    }

    /**
     * Creates an inventory using provided test data.
     * Copies each item to protect the internal collection.
     *
     * @param initialInventory the starting inventory
     */
    public InventoryManager(List<InventoryItem> initialInventory) {

        if (initialInventory == null) {
            throw new IllegalArgumentException(
                    "Initial inventory cannot be null.");
        }

        inventory = new ArrayList<>();

        for (InventoryItem item : initialInventory) {
            inventory.add(copyItem(item));
        }
    }

    /**
     * Creates a separate inventory item so callers cannot
     * change the internal quantity through a returned object.
     *
     * @param item the original inventory item
     * @return an independent inventory item
     */
    private InventoryItem copyItem(InventoryItem item) {
        if (item == null) {
            throw new IllegalArgumentException(
                    "Inventory item cannot be null.");
        }

        return new InventoryItem(
                item.getProduct(),
                item.getQuantityInStock());
    }

    /**
     * Returns an immutable list of independent inventory items.
     *
     * @return a snapshot of the current inventory
     */
    @Override
    public synchronized List<InventoryItem> getAllInventoryItems() {

        List<InventoryItem> copies = new ArrayList<>();

        for (InventoryItem item : inventory) {
            copies.add(copyItem(item));
        }

        return List.copyOf(copies);
    }

    /**
     * Returns inventory sorted alphabetically by product name.
     *
     * @return a sorted inventory snapshot
     */
    @Override
    public synchronized List<InventoryItem>
            getInventoryItemsSortedByName() {

        List<InventoryItem> sorted =
                new ArrayList<>(getAllInventoryItems());

        sorted.sort(
                Comparator.comparing(
                        item -> item.getProduct()
                                .getName()
                                .toLowerCase(Locale.ROOT)));

        return List.copyOf(sorted);
    }

    /**
     * Returns inventory sorted by manufacture date.
     *
     * @return a sorted inventory snapshot
     */
    @Override
    public synchronized List<InventoryItem>
            getInventoryItemsSortedByDate() {

        List<InventoryItem> sorted =
                new ArrayList<>(getAllInventoryItems());

        sorted.sort(
                Comparator.comparing(
                        item -> item.getProduct()
                                .getDateOfManufacture()));

        return List.copyOf(sorted);
    }

    /**
     * Returns inventory sorted by product price.
     *
     * @return a sorted inventory snapshot
     */
    @Override
    public synchronized List<InventoryItem>
            getInventoryItemsSortedByPrice() {

        List<InventoryItem> sorted =
                new ArrayList<>(getAllInventoryItems());

        sorted.sort(
                Comparator.comparingDouble(
                        item -> item.getProduct()
                                .getPrice()));

        return List.copyOf(sorted);
    }

    /**
     * Finds an inventory item by its product ID.
     *
     * @param productId the requested product ID
     * @return an independent copy, or null if not found
     */
    @Override
    public synchronized InventoryItem
            getInventoryItemByProductId(int productId) {

        for (InventoryItem item : inventory) {

            if (item.getProduct().getId() == productId) {
                return copyItem(item);
            }
        }

        return null;
    }

    /**
     * Searches inventory names without regard to case.
     *
     * @param searchTerm product name or partial name
     * @return matching inventory item copies
     */
    @Override
    public synchronized List<InventoryItem>
            searchProductsByName(String searchTerm) {

        if (searchTerm == null || searchTerm.isBlank()) {
            return List.of();
        }

        String normalized =
                searchTerm.trim().toLowerCase(Locale.ROOT);

        List<InventoryItem> matches = new ArrayList<>();

        for (InventoryItem item : inventory) {

            if (item.getProduct().getName()
                    .toLowerCase(Locale.ROOT)
                    .contains(normalized)) {

                matches.add(copyItem(item));
            }
        }

        return List.copyOf(matches);
    }

    /**
     * Searches inventory descriptions without regard to case.
     *
     * @param searchTerm product description or partial text
     * @return matching inventory item copies
     */
    @Override
    public synchronized List<InventoryItem>
            searchProductsByDescription(String searchTerm) {

        if (searchTerm == null || searchTerm.isBlank()) {
            return List.of();
        }

        String normalized =
                searchTerm.trim().toLowerCase(Locale.ROOT);

        List<InventoryItem> matches = new ArrayList<>();

        for (InventoryItem item : inventory) {

            if (item.getProduct().getDescription()
                    .toLowerCase(Locale.ROOT)
                    .contains(normalized)) {

                matches.add(copyItem(item));
            }
        }

        return List.copyOf(matches);
    }

    /**
     * Adds an item if its product ID is not already present.
     *
     * @param item inventory item to add
     * @return true if successfully added
     */
    @Override
    public synchronized boolean addInventoryItem(InventoryItem item) {

        if (item == null || item.getProduct() == null) {
            return false;
        }

        if (getInventoryItemByProductId(
                item.getProduct().getId()) != null) {
            return false;
        }

        return inventory.add(copyItem(item));
    }

    /**
     * Updates product information while preserving stock.
     *
     * @param updatedProduct updated product
     * @return true if the product was updated
     */
    @Override
    public synchronized boolean updateProduct(Product updatedProduct) {

        if (updatedProduct == null) {
            return false;
        }

        for (int i = 0; i < inventory.size(); i++) {

            InventoryItem current = inventory.get(i);

            if (current.getProduct().getId()
                    == updatedProduct.getId()) {

                inventory.set(
                        i,
                        new InventoryItem(
                                updatedProduct,
                                current.getQuantityInStock()));

                return true;
            }
        }

        return false;
    }

    /**
     * Changes the quantity of an existing product.
     *
     * @param productId the product ID
     * @param quantityInStock the new quantity
     * @return true if the quantity was updated
     */
    @Override
    public synchronized boolean updateQuantity(
            int productId, int quantityInStock) {

        if (quantityInStock < 0) {
            return false;
        }

        for (int i = 0; i < inventory.size(); i++) {

            InventoryItem current = inventory.get(i);

            if (current.getProduct().getId() == productId) {

                inventory.set(
                        i,
                        new InventoryItem(
                                current.getProduct(),
                                quantityInStock));

                return true;
            }
        }

        return false;
    }

    /**
     * Removes an inventory item by product ID.
     *
     * @param productId the ID to remove
     * @return true if the item was removed
     */
    @Override
    public synchronized boolean removeProductById(int productId) {

        for (int i = 0; i < inventory.size(); i++) {

            if (inventory.get(i).getProduct().getId()
                    == productId) {

                inventory.remove(i);
                return true;
            }
        }

        return false;
    }

    /**
     * Removes every inventory item.
     */
    @Override
    public synchronized void clearInventory() {
        inventory.clear();
    }
}
