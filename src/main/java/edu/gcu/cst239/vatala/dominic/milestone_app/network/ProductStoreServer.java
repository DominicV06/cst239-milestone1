
package edu.gcu.cst239.vatala.dominic.milestone_app.network;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import edu.gcu.cst239.vatala.dominic.milestone_app.services.FileService;
import edu.gcu.cst239.vatala.dominic.milestone_app.services.InventoryManager;
import edu.gcu.cst239.vatala.dominic.milestone_app.services.InventoryService;
import edu.gcu.cst239.vatala.dominic.milestone_app.services.ProductCommandService;

/**
 * Runs the networked Product Store server.
 * Handles one connected client at a time.
 */
public final class ProductStoreServer {

    public static final int DEFAULT_PORT = 5050;

    private ProductStoreServer() {
        // Utility class.
    }

    /**
     * Starts the server and loads the shared inventory.
     *
     * @param args optional TCP port number
     */
    public static void main(String[] args) {
        try {
            int port = getPort(args);

            InventoryService inventory = loadInventory();

            ProductCommandService commands =
                    new ProductCommandService(inventory);

            startServer(port, commands);

        } catch (IOException | IllegalArgumentException exception) {
            System.err.println(
                    "Server error: " + exception.getMessage());
            System.exit(1);
        }
    }

    /**
     * Accepts clients one at a time and processes their commands.
     *
     * @param port TCP port
     * @param commands service that processes requests
     * @throws IOException if the server cannot listen
     */
    public static void startServer(
            int port, ProductCommandService commands)
            throws IOException {

        try (ServerSocket server = new ServerSocket(port)) {

            System.out.println(
                    "Product Store server listening on port " + port);

            while (true) {

                try (Socket client = server.accept();
                     BufferedReader input = new BufferedReader(
                             new InputStreamReader(
                                     client.getInputStream(),
                                     StandardCharsets.UTF_8));
                     BufferedWriter output = new BufferedWriter(
                             new OutputStreamWriter(
                                     client.getOutputStream(),
                                     StandardCharsets.UTF_8))) {

                    System.out.println("Client connected.");

                    String command;

                    while ((command = input.readLine()) != null) {

                        if (command.trim().equals(".")) {
                            break;
                        }

                        String response = commands.execute(command);

                        output.write(response);
                        output.newLine();
                        output.flush();
                    }

                    System.out.println("Client disconnected.");

                } catch (IOException exception) {
                    System.err.println(
                            "Client error: " + exception.getMessage());
                }
            }
        }
    }

    /**
     * Loads the Product Store JSON resources into the existing
     * InventoryManager. This also works from a packaged JAR.
     *
     * @return the shared inventory service
     * @throws IOException if JSON resources cannot be loaded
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
                "Loaded " +
                inventory.getAllInventoryItems().size() +
                " products from JSON.");

        return inventory;
    }

    /**
     * Copies a packaged JSON resource to a temporary file.
     *
     * @param name JSON resource name
     * @param destination temporary file path
     * @throws IOException if the resource is missing or unreadable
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
     * Reads the optional port argument.
     *
     * @param args command-line arguments
     * @return valid TCP port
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
