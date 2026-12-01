
package edu.gcu.cst239.vatala.dominic.milestone_app.network;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Command-line client for the networked Product Store.
 * Sends commands to the server and displays JSON responses.
 */
public final class ProductStoreClient {

    private ProductStoreClient() {
        // Prevents creating instances of this utility class.
    }

    /**
     * Connects to the Product Store server and starts the client.
     *
     * @param args optional server host and port
     */
    public static void main(String[] args) {

        String host = "localhost";
        int port = ProductStoreServer.DEFAULT_PORT;

        try {
            if (args.length > 0) {
                host = args[0];
            }

            if (args.length > 1) {
                port = Integer.parseInt(args[1]);
            }

            if (args.length > 2 || port < 1 || port > 65535) {
                System.out.println(
                        "Usage: ProductStoreClient [host] [port]");
                return;
            }

            runClient(host, port);

        } catch (NumberFormatException exception) {
            System.out.println("Invalid port number.");
        }
    }

    /**
     * Connects to the server and handles console commands.
     *
     * @param host server hostname
     * @param port server TCP port
     */
    public static void runClient(String host, int port) {

        try (Socket socket = new Socket(host, port);
             BufferedReader serverInput = new BufferedReader(
                     new InputStreamReader(
                             socket.getInputStream(),
                             StandardCharsets.UTF_8));
             BufferedWriter serverOutput = new BufferedWriter(
                     new OutputStreamWriter(
                             socket.getOutputStream(),
                             StandardCharsets.UTF_8));
             BufferedReader keyboard = new BufferedReader(
                     new InputStreamReader(
                             System.in, StandardCharsets.UTF_8))) {

            System.out.println(
                    "Connected to Product Store server at "
                    + host + ":" + port);

            System.out.println(
                    "Commands: ALL, GET id, FIND text, "
                    + "DELETE id, SORT NAME, SORT PRICE");

            System.out.println(
                    "Enter a period (.) to disconnect.");

            String command;

            while (true) {
                System.out.print("ProductStore> ");

                command = keyboard.readLine();

                if (command == null || command.trim().equals(".")) {
                    serverOutput.write(".");
                    serverOutput.newLine();
                    serverOutput.flush();
                    break;
                }

                serverOutput.write(command);
                serverOutput.newLine();
                serverOutput.flush();

                String response = serverInput.readLine();

                if (response == null) {
                    System.out.println(
                            "Server closed the connection.");
                    break;
                }

                System.out.println(response);
            }

            System.out.println("Disconnected from server.");

        } catch (IOException exception) {
            System.err.println(
                    "Client error: " + exception.getMessage());
        }
    }
}
