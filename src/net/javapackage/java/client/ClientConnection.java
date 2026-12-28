package net.javapackage.java.client;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

import net.javapackage.java.common.Request;
import net.javapackage.java.common.Response;

public class ClientConnection {
    private Socket socket;
    private ObjectOutputStream output;
    private ObjectInputStream input;

    public synchronized void connect(String host, int port) throws IOException {
        disconnect();
        Socket newSocket = new Socket(host, port);
        try {
            ObjectOutputStream newOutput = new ObjectOutputStream(newSocket.getOutputStream());
            ObjectInputStream newInput = new ObjectInputStream(newSocket.getInputStream());
            socket = newSocket;
            output = newOutput;
            input = newInput;
        } catch (IOException e) {
            newSocket.close();
            throw e;
        }
    }

    public synchronized Response send(Request request) throws IOException {
        if (socket == null || socket.isClosed() || output == null || input == null)
            throw new IOException("Not connected");
        try {
            output.writeObject(request);
            output.flush();
            Object response = input.readObject();
            if (!(response instanceof Response))
                throw new IOException("Server returned an invalid response");
            return (Response) response;
        } catch (ClassNotFoundException e) {
            throw new IOException("Server returned an unknown response type", e);
        }
    }

    public synchronized void disconnect() {
        if (socket != null) {
            try { socket.close(); } catch (IOException ignored) { }
        }
        socket = null;
        output = null;
        input = null;
    }

    public synchronized boolean isConnected() {
        return socket != null && !socket.isClosed();
    }
}
