package net.javapackage.java.server;

import java.nio.file.Path;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;

import net.javapackage.java.server.ui.AdminPanel;

public class Server extends JFrame {
    public static final int PORT = 9320;
    private final BankDatabase database;
    private final BankService service;
    private final ExecutorService clientPool = Executors.newCachedThreadPool();
    private volatile boolean running;
    private ServerSocket serverSocket;
    private Thread listenerThread;

    public Server() throws IOException {
        database = new BankDatabase(
            Path.of("data", "accounts.txt"),
            Path.of("data", "transactions.txt")
        );
        service = new BankService(database);

        setTitle("Banking Server - Port " + PORT);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(760, 520);
        setLocationRelativeTo(null);
        add(new AdminPanel(service));
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent event) {
                stopServer();
                dispose();
                System.exit(0);
            }
        });
    }

    public synchronized void startServer() {
        if (running) return;
        running = true;
        listenerThread = new Thread(this::acceptClients, "bank-server-listener");
        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    private void acceptClients() {
        try (ServerSocket socket = new ServerSocket(PORT)) {
            serverSocket = socket;
            while (running) {
                try {
                    Socket client = socket.accept();
                    clientPool.execute(new ClientHandler(client, service));
                } catch (IOException e) {
                    if (running) {
                        System.err.println("Server accept error: " + e.getMessage());
                    }
                }
            }
        } catch (IOException e) {
            running = false;
            SwingUtilities.invokeLater(() ->
                    javax.swing.JOptionPane.showMessageDialog(this,
                            "Could not start server on port " + PORT + ": " + e.getMessage(),
                            "Server error",
                            javax.swing.JOptionPane.ERROR_MESSAGE));
        }
    }

    public synchronized void stopServer() {
        running = false;
        if (serverSocket != null && !serverSocket.isClosed()) {
            try { serverSocket.close(); } catch (IOException ignored) { }
        }
        clientPool.shutdownNow();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                Server server = new Server();
                server.setVisible(true);
                server.startServer();
            } catch (IOException e) {
                javax.swing.JOptionPane.showMessageDialog(null,
                        "Could not initialize server: " + e.getMessage(),
                        "Server error",
                        javax.swing.JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}