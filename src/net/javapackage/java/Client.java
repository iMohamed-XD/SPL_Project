package net.javapackage.java;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class Client {
    private static final String HOST = "localhost";
    private static final int PORT = 10000;

    public static void main(String[] args) {
        try (Socket socket = new Socket(HOST, PORT);
                BufferedReader serverInput = new BufferedReader(
                        new InputStreamReader(socket.getInputStream()));
                PrintWriter serverOutput = new PrintWriter(socket.getOutputStream(), true)) {
            System.out.println("Connected to " + HOST + ":" + PORT
                    + ". Enter a message, or press Ctrl+Z to quit.");

            String message;
            while ((message = IO.readln()) != null) {
                serverOutput.println(message);
                System.out.println(serverInput.readLine());
            }
        } catch (IOException e) {
            System.err.println("Client error: " + e.getMessage());
        }
    }
}
