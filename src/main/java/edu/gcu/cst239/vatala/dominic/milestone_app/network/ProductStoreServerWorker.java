
package edu.gcu.cst239.vatala.dominic.milestone_app.network;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

import edu.gcu.cst239.vatala.dominic.milestone_app.services.InventoryService;
import edu.gcu.cst239.vatala.dominic.milestone_app.services.ProductCommandService;

/**
 * Handles one client connection for the Product Store server.
 * Each worker runs on its own thread and uses the same
 * shared InventoryService.
 */
public class ProductStoreServerWorker implements Runnable {

    private final Socket clientSocket;
    private final InventoryService inventoryService;

    /**
     * Creates a worker for one connected client.
     *
     * @param clientSocket the connected client socket
     * @param inventoryService the shared inventory service
     */
    public ProductStoreServerWorker(
            Socket clientSocket,
            InventoryService inventoryService) {

        this.clientSocket = Objects.requireNonNull(
                clientSocket, "Client socket is required");

        this.inventoryService = Objects.requireNonNull(
                inventoryService, "Inventory service is required");
    }

    /**
     * Processes commands from one connected client.
     * Each command is passed to ProductCommandService,
     * and a JSON response is returned to the client.
     */
    @Override
    public void run() {

        ProductCommandService commandService =
                new ProductCommandService(inventoryService);

        try (Socket socket = clientSocket;
             BufferedReader input = new BufferedReader(
                     new InputStreamReader(
                             socket.getInputStream(),
                             StandardCharsets.UTF_8));
             BufferedWriter output = new BufferedWriter(
                     new OutputStreamWriter(
                             socket.getOutputStream(),
                             StandardCharsets.UTF_8))) {

            System.out.println(
                    "Client connected: "
                    + socket.getRemoteSocketAddress());

            String command;

            while ((command = input.readLine()) != null) {

                if (command.trim().equals(".")) {
                    break;
                }

                // Show the received command in the server console.
                System.out.println(
                        "Client "
                        + socket.getRemoteSocketAddress()
                        + " requested: " + command);

                // Process the command using shared inventory.
                String response =
                        commandService.execute(command);

                // Send one JSON response for each command.
                output.write(response);
                output.newLine();
                output.flush();
            }

            System.out.println(
                    "Client disconnected: "
                    + socket.getRemoteSocketAddress());

        } catch (IOException exception) {

            // An error with one client should not stop the server.
            System.err.println(
                    "Client connection error: "
                    + exception.getMessage());
        }
    }
}
