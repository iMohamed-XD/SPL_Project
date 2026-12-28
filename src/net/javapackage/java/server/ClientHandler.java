package net.javapackage.java.server;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

import net.javapackage.java.common.Request;
import net.javapackage.java.common.Response;

public class ClientHandler implements Runnable {
    private final Socket socket;
    private final BankService service;
    private String authenticatedAccountNumber;

    public ClientHandler(Socket socket, BankService service) {
        this.socket = socket;
        this.service = service;
    }

    @Override
    public void run() {
        try (Socket clientSocket = socket;
             ObjectInputStream input = new ObjectInputStream(clientSocket.getInputStream());
             ObjectOutputStream output = new ObjectOutputStream(clientSocket.getOutputStream())) {
            while (!clientSocket.isClosed()) {
                Object object = input.readObject();
                if (!(object instanceof Request)) {
                    output.writeObject(new Response(false, "Invalid request"));
                    output.flush();
                    continue;
                }
                Request request = (Request) object;
                Response response = handle(request);
                output.writeObject(response);
                output.flush();
            }
        } catch (IOException | ClassNotFoundException e) {
            // Normal disconnects and malformed stream endings end this handler.
        }
    }

    private synchronized Response handle(Request request) {
        String action = request.getAction();
        if (action == null) return new Response(false, "Request action is required");

        if (Request.LOGIN.equals(action)) {
            if (request.getAccountNumber() == null || request.getPin() == null)
                return new Response(false, "Account number and PIN are required");
            Response response = service.login(request.getAccountNumber(), request.getPin());
            if (response.isSuccess()) authenticatedAccountNumber = request.getAccountNumber();
            return response;
        }

        if (authenticatedAccountNumber == null)
            return new Response(false, "Login required");
        if (request.getAccountNumber() != null
                && !authenticatedAccountNumber.equals(request.getAccountNumber()))
            return new Response(false, "Request account does not match the logged-in account");

        switch (action) {
            case Request.GET_BALANCE:
                return service.getBalance(authenticatedAccountNumber);
            case Request.WITHDRAW:
                return service.withdraw(authenticatedAccountNumber, request.getAmount());
            case Request.TRANSFER:
                return service.transfer(authenticatedAccountNumber,
                        request.getDestinationAccountNumber(), request.getAmount());
            case Request.GET_STATEMENT:
                return service.getStatement(authenticatedAccountNumber);
            default:
                return new Response(false, "Unknown request action");
        }
    }
}
