package net.javapackage.java.server;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.util.concurrent.ExecutionException;

public class Server extends JFrame {
    private static final long serialVersionUID = 1L;
    private static final int DEFAULT_PORT = 10000;
    private static final String STOPPED_STATUS = "Stopped";

    private final JTextField portField = new JTextField(
            Integer.toString(DEFAULT_PORT), 6);
    private final JButton startButton = new JButton("Start");
    private final JButton stopButton = new JButton("Stop");
    private final JTextArea activityArea = new JTextArea();
    private final JLabel statusLabel = new JLabel(STOPPED_STATUS);
    private final Set<Socket> activeClients = ConcurrentHashMap.newKeySet();

    private volatile boolean running;
    private volatile boolean closing;
    private transient ServerSocket serverSocket;
    private transient ExecutorService clientHandlers;

    public Server() {
        super("Socket Server");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(520, 400);
        setLocationRelativeTo(null);

        activityArea.setEditable(false);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controls.add(new JLabel("Port:"));
        controls.add(portField);
        controls.add(startButton);
        controls.add(stopButton);
        controls.add(statusLabel);

        add(controls, BorderLayout.NORTH);
        add(new JScrollPane(activityArea), BorderLayout.CENTER);
        stopButton.setEnabled(false);

        startButton.addActionListener(event -> startServer());
        stopButton.addActionListener(event -> stopServer());
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent event) {
                closing = true;
                stopServer();
                dispose();
            }
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Server().setVisible(true));
    }

    private void startServer() {
        final int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
            if (port < 1 || port > 65535) {
                throw new NumberFormatException("Port must be between 1 and 65535");
            }
        } catch (NumberFormatException e) {
            appendActivity("Invalid port: " + e.getMessage());
            return;
        }

        startButton.setEnabled(false);
        portField.setEnabled(false);
        statusLabel.setText("Starting...");

        new SwingWorker<ServerSocket, Void>() {
            @Override
            protected ServerSocket doInBackground() throws IOException {
                return new ServerSocket(port);
            }

            @Override
            protected void done() {
                try {
                    ServerSocket listener = get();
                    if (closing) {
                        listener.close();
                        return;
                    }

                    serverSocket = listener;
                    clientHandlers = Executors.newCachedThreadPool();
                    running = true;
                    stopButton.setEnabled(true);
                    statusLabel.setText("Listening on " + port);
                    appendActivity("Server listening on port " + port);
                    Thread acceptor = new Thread(
                            () -> acceptClients(listener, clientHandlers),
                            "socket-server-acceptor");
                    acceptor.start();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    startupFailed("Server startup was interrupted");
                } catch (ExecutionException e) {
                    startupFailed("Could not start server: "
                            + e.getCause().getMessage());
                } catch (IOException e) {
                    startupFailed("Could not close server socket: " + e.getMessage());
                }
            }
        }.execute();
    }

    private void acceptClients(ServerSocket listener, ExecutorService handlers) {
        try {
            while (running) {
                Socket clientSocket = listener.accept();
                activeClients.add(clientSocket);
                appendActivity("Client connected: " + clientSocket.getRemoteSocketAddress());
                submitClientHandler(clientSocket, handlers);
            }
        } catch (IOException e) {
            if (running) {
                appendActivity("Server error: " + e.getMessage());
            }
        } finally {
            closeSocket(listener);
            if (serverSocket == listener) {
                serverSocket = null;
                running = false;
                closeActiveClients();
                handlers.shutdownNow();
                SwingUtilities.invokeLater(() -> {
                    if (!closing) {
                        startButton.setEnabled(true);
                        stopButton.setEnabled(false);
                        portField.setEnabled(true);
                        statusLabel.setText(STOPPED_STATUS);
                    }
                });
            }
        }
    }

    private void submitClientHandler(Socket clientSocket, ExecutorService handlers) {
        try {
            handlers.execute(() -> handleClient(clientSocket));
        } catch (RejectedExecutionException e) {
            activeClients.remove(clientSocket);
            closeSocket(clientSocket);
            appendActivity("Could not start client handler: " + e.getMessage());
        }
    }

    private void handleClient(Socket clientSocket) {
        try (Socket socket = clientSocket;
                BufferedReader input = new BufferedReader(
                        new InputStreamReader(socket.getInputStream()));
                PrintWriter output = new PrintWriter(socket.getOutputStream(), true)) {
            String message;
            while ((message = input.readLine()) != null) {
                output.println("Server received: " + message);
                appendActivity("Received from " + socket.getRemoteSocketAddress()
                        + ": " + message);
            }
        } catch (IOException e) {
            if (running) {
                appendActivity("Client connection error: " + e.getMessage());
            }
        } finally {
            activeClients.remove(clientSocket);
            appendActivity("Client disconnected: "
                    + clientSocket.getRemoteSocketAddress());
        }
    }

    private void stopServer() {
        running = false;
        stopButton.setEnabled(false);
        statusLabel.setText("Stopping...");

        if (serverSocket != null) {
            closeSocket(serverSocket);
        }
        closeActiveClients();
        if (clientHandlers != null) {
            clientHandlers.shutdownNow();
        }
    }

    private void closeActiveClients() {
        for (Socket clientSocket : activeClients) {
            closeSocket(clientSocket);
        }
    }

    private void closeSocket(Socket socket) {
        try {
            socket.close();
        } catch (IOException e) {
            appendActivity("Error closing connection: " + e.getMessage());
        }
    }

    private void closeSocket(ServerSocket socket) {
        try {
            socket.close();
        } catch (IOException e) {
            appendActivity("Error closing server socket: " + e.getMessage());
        }
    }

    private void startupFailed(String message) {
        appendActivity(message);
        startButton.setEnabled(!closing);
        portField.setEnabled(!closing);
        statusLabel.setText(STOPPED_STATUS);
    }

    private void appendActivity(String message) {
        if (SwingUtilities.isEventDispatchThread()) {
            activityArea.append(message + System.lineSeparator());
        } else {
            SwingUtilities.invokeLater(() -> appendActivity(message));
        }
    }
}
