package net.javapackage.java.client;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.concurrent.ExecutionException;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

public class Client extends JFrame {
    private static final String DEFAULT_HOST = "localhost";
    private static final int DEFAULT_PORT = 10000;
    private static final String DISCONNECTED_STATUS = "Disconnected";

    private final JTextField hostField = new JTextField(DEFAULT_HOST, 12);
    private final JTextField portField = new JTextField(
            Integer.toString(DEFAULT_PORT), 6);
    private final JTextField messageField = new JTextField();
    private final JButton connectButton = new JButton("Connect");
    private final JButton disconnectButton = new JButton("Disconnect");
    private final JButton sendButton = new JButton("Send");
    private final JTextArea conversationArea = new JTextArea();
    private final JLabel statusLabel = new JLabel(DISCONNECTED_STATUS);

    private transient Socket socket;
    private transient BufferedReader serverInput;
    private transient PrintWriter serverOutput;
    private boolean closing;

    public Client() {
        super("Socket Client");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(560, 420);
        setLocationRelativeTo(null);

        conversationArea.setEditable(false);
        JPanel connectionControls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        connectionControls.add(new JLabel("Host:"));
        connectionControls.add(hostField);
        connectionControls.add(new JLabel("Port:"));
        connectionControls.add(portField);
        connectionControls.add(connectButton);
        connectionControls.add(disconnectButton);
        connectionControls.add(statusLabel);

        JPanel messageControls = new JPanel(new BorderLayout(6, 0));
        messageControls.add(messageField, BorderLayout.CENTER);
        messageControls.add(sendButton, BorderLayout.EAST);

        add(connectionControls, BorderLayout.NORTH);
        add(new JScrollPane(conversationArea), BorderLayout.CENTER);
        add(messageControls, BorderLayout.SOUTH);
        setConnectedControls(false);

        connectButton.addActionListener(event -> connect());
        disconnectButton.addActionListener(event -> disconnect());
        sendButton.addActionListener(event -> sendMessage());
        messageField.addActionListener(event -> sendMessage());
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent event) {
                closing = true;
                closeSocket();
                dispose();
            }
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Client().setVisible(true));
    }

    private void connect() {
        final String host = hostField.getText().trim();
        final int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
            if (host.isEmpty() || port < 1 || port > 65535) {
                throw new NumberFormatException("Enter a host and a port from 1 to 65535");
            }
        } catch (NumberFormatException e) {
            appendConversation("Invalid connection settings: " + e.getMessage());
            return;
        }

        connectButton.setEnabled(false);
        hostField.setEnabled(false);
        portField.setEnabled(false);
        statusLabel.setText("Connecting...");

        new SwingWorker<Socket, Void>() {
            @Override
            protected Socket doInBackground() throws IOException {
                return new Socket(host, port);
            }

            @Override
            protected void done() {
                try {
                    Socket connectedSocket = get();
                    if (closing) {
                        connectedSocket.close();
                        return;
                    }

                    socket = connectedSocket;
                    serverInput = new BufferedReader(
                            new InputStreamReader(socket.getInputStream()));
                    serverOutput = new PrintWriter(socket.getOutputStream(), true);
                    setConnectedControls(true);
                    statusLabel.setText("Connected");
                    appendConversation("Connected to " + host + ":" + port);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    connectionFailed("Connection was interrupted");
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    connectionFailed("Could not connect: " + cause.getMessage());
                } catch (IOException e) {
                    closeSocket();
                    connectionFailed("Could not open connection streams: "
                            + e.getMessage());
                }
            }
        }.execute();
    }

    private void sendMessage() {
        String message = messageField.getText();
        if (message.trim().isEmpty() || socket == null) {
            return;
        }

        Socket currentSocket = socket;
        BufferedReader currentInput = serverInput;
        PrintWriter currentOutput = serverOutput;
        setSendingControls(true);

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws IOException {
                currentOutput.println(message);
                if (currentOutput.checkError()) {
                    throw new IOException("Failed to send message");
                }
                String response = currentInput.readLine();
                if (response == null) {
                    throw new IOException("Server closed the connection");
                }
                return response;
            }

            @Override
            protected void done() {
                try {
                    appendConversation("You: " + message);
                    appendConversation("Server: " + get());
                    messageField.setText("");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    appendConversation("Message receive was interrupted");
                } catch (ExecutionException e) {
                    appendConversation("Communication error: "
                            + e.getCause().getMessage());
                    if (socket == currentSocket) {
                        closeSocket();
                        setConnectedControls(false);
                        statusLabel.setText(DISCONNECTED_STATUS);
                    }
                } finally {
                    if (socket == currentSocket) {
                        setSendingControls(false);
                    }
                }
            }
        }.execute();
    }

    private void disconnect() {
        closeSocket();
        setConnectedControls(false);
        statusLabel.setText(DISCONNECTED_STATUS);
        appendConversation(DISCONNECTED_STATUS);
    }

    private void closeSocket() {
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException e) {
                appendConversation("Error closing connection: " + e.getMessage());
            } finally {
                socket = null;
                serverInput = null;
                serverOutput = null;
            }
        }
    }

    private void connectionFailed(String message) {
        appendConversation(message);
        if (!closing) {
            setConnectedControls(false);
            statusLabel.setText(DISCONNECTED_STATUS);
        }
    }

    private void setConnectedControls(boolean connected) {
        connectButton.setEnabled(!connected);
        disconnectButton.setEnabled(connected);
        hostField.setEnabled(!connected);
        portField.setEnabled(!connected);
        messageField.setEnabled(connected);
        sendButton.setEnabled(connected);
    }

    private void setSendingControls(boolean sending) {
        messageField.setEnabled(!sending);
        sendButton.setEnabled(!sending);
        disconnectButton.setEnabled(!sending);
    }

    private void appendConversation(String message) {
        conversationArea.append(message + System.lineSeparator());
    }
}
