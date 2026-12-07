
package edu.gcu.cst239.vatala.dominic.milestone_app.network;

import java.io.IOException;
import java.io.InputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import edu.gcu.cst239.vatala.dominic.milestone_app.services.FileService;
import edu.gcu.cst239.vatala.dominic.milestone_app.services.InventoryManager;
import edu.gcu.cst239.vatala.dominic.milestone_app.services.InventoryService;

/**
 * Runs the threaded networked Product Store server.
 * Accepts multiple clients and starts a separate worker
 * thread for each connected client.
 *
 * All workers share the same InventoryService.
 */
public final class ProductStoreServer {

    /** Default TCP port for the Product Store server. */
    public static final int DEFAULT_PORT = 5050;

    private ProductStoreServer() {
        // Prevents creating instances of this utility class.
    }

    /**
     * Starts the server and loads the shared inventory.
     *
     * @param args optional TCP port number
     */
    public static void main(String[] args) {
        try {
            int port = getPort(args);

            // Create one inventory service shared by all clients.
            InventoryService inventory = loadInventory();

            // Start the threaded server.
            startServer(port, inventory);

        } catch (IOException | IllegalArgumentException exception) {
            System.err.println(
                    "Server error: " + exception.getMessage());
            System.exit(1);
        }
    }

    /**
     * Starts a threaded TCP server for the Product Store.
     * Each accepted client receives its own worker thread.
     *
     * @param port TCP port used by the server
     * @param inventoryService shared inventory for all clients
     * @throws IOException if the server cannot listen
     */
    public static void startServer(
            int port,
            InventoryService inventoryService) throws IOException {

        try (ServerSocket server = new ServerSocket(port)) {

            System.out.println(
                    "Dominic Vatala - Threaded Product Store Server");

            System.out.println(
                    "Product Store server listening on port " + port);

            while (true) {

                // Accept a new client connection.
                Socket client = server.accept();

                // Create a worker using the shared inventory.
                ProductStoreServerWorker worker =
                        new ProductStoreServerWorker(
                                client, inventoryService);

                // Give each client its own thread.
                Thread clientThread = new Thread(worker);

                // Start the worker and accept the next client.
                clientThread.start();
            }
        }
    }

    /**
     * Loads the packaged JSON data into one shared inventory.
     *
     * @return the InventoryService used by all workers
     * @throws IOException if the JSON resources cannot be loaded
     */
    private static InventoryService loadInventory()
            throws IOException {

        Path directory =
                Files.createTempDirectory("product-store-");

        directory.toFile().deleteOnExit();

        Path products = directory.resolve("products.json");
        Path categories = directory.resolve("categories.json");

        copyResource("products.json", products);
        copyResource("categories.json", categories);

        FileService files =
                new FileService(products, categories);

        InventoryService inventory =
                new InventoryManager(
                        files.loadInventoryItems(10));

        System.out.println(
                "Loaded "
                + inventory.getAllInventoryItems().size()
                + " products from JSON.");

        return inventory;
    }

    /**
     * Copies a JSON resource from the executable JAR
     * into a temporary file for FileService.
     *
     * @param name JSON resource filename
     * @param destination destination file path
     * @throws IOException if the resource cannot be read
     */
    private static void copyResource(
            String name, Path destination) throws IOException {

        try (InputStream input =
                     ProductStoreServer.class.getClassLoader()
                             .getResourceAsStream(name)) {

            if (input == null) {
                throw new IOException(
                        "Missing JSON resource: " + name);
            }

            Files.copy(
                    input,
                    destination,
                    StandardCopyOption.REPLACE_EXISTING);

            destination.toFile().deleteOnExit();
        }
    }

    /**
     * Validates the optional server port argument.
     *
     * @param args command-line arguments
     * @return a valid TCP port
     */
    private static int getPort(String[] args) {

        if (args.length == 0) {
            return DEFAULT_PORT;
        }

        if (args.length != 1) {
            throw new IllegalArgumentException(
                    "Usage: ProductStoreServer [port]");
        }

        try {
            int port = Integer.parseInt(args[0]);

            if (port >= 1 && port <= 65535) {
                return port;
            }

        } catch (NumberFormatException exception) {
            // Invalid port is handled below.
        }

        throw new IllegalArgumentException(
                "Port must be between 1 and 65535.");
    }
}
