package net.javapackage.java.client;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.io.IOException;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import net.javapackage.java.client.ui.DashboardPanel;
import net.javapackage.java.client.ui.LoginPanel;
import net.javapackage.java.client.ui.StatementPanel;
import net.javapackage.java.client.ui.TransferPanel;

public class Client extends JFrame {
    private static final String DEFAULT_HOST = "localhost";
    private static final int DEFAULT_PORT = 9320;

    private final ClientConnection connection = new ClientConnection();
    private final JTextField hostField = new JTextField(DEFAULT_HOST, 12);
    private final JTextField portField = new JTextField(Integer.toString(DEFAULT_PORT), 6);
    private final JLabel statusLabel = new JLabel("Disconnected");
    private final JButton connectButton = new JButton("Connect");
    private final JButton disconnectButton = new JButton("Disconnect");

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);
    private final LoginPanel loginPanel = new LoginPanel(this);
    private final DashboardPanel dashboardPanel = new DashboardPanel(this);
    private final TransferPanel transferPanel = new TransferPanel(this);
    private final StatementPanel statementPanel = new StatementPanel(this);

    private String accountNumber;

    public Client() {
        super("Banking ATM Client");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(760, 520);
        setLocationRelativeTo(null);

        JPanel connectionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        connectionPanel.add(new JLabel("Host:"));
        connectionPanel.add(hostField);
        connectionPanel.add(new JLabel("Port:"));
        connectionPanel.add(portField);
        connectionPanel.add(connectButton);
        connectionPanel.add(disconnectButton);
        connectionPanel.add(statusLabel);
        add(connectionPanel, BorderLayout.NORTH);

        cards.add(loginPanel, "login");
        cards.add(dashboardPanel, "dashboard");
        cards.add(transferPanel, "transfer");
        cards.add(statementPanel, "statement");
        add(cards, BorderLayout.CENTER);

        disconnectButton.setEnabled(false);
        connectButton.addActionListener(event -> connect());
        disconnectButton.addActionListener(event -> {
            connection.disconnect();
            statusLabel.setText("Disconnected");
            connectButton.setEnabled(true);
            disconnectButton.setEnabled(false);
            hostField.setEnabled(true);
            portField.setEnabled(true);
            showLogin();
        });
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent event) {
                connection.disconnect();
                dispose();
            }
        });
        showLogin();
    }

    private void connect() {
        final String host = hostField.getText().trim();
        final int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
            if (host.isEmpty() || port < 1 || port > 65535)
                throw new NumberFormatException("Use a port from 1 to 65535");
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Invalid connection settings: " + e.getMessage(),
                    "Connection", JOptionPane.ERROR_MESSAGE);
            return;
        }
        connectButton.setEnabled(false);
        statusLabel.setText("Connecting...");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws IOException {
                connection.connect(host, port);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    statusLabel.setText("Connected");
                    disconnectButton.setEnabled(true);
                    hostField.setEnabled(false);
                    portField.setEnabled(false);
                } catch (Exception e) {
                    connectButton.setEnabled(true);
                    statusLabel.setText("Disconnected");
                    Throwable cause = e.getCause();
                    JOptionPane.showMessageDialog(Client.this,
                            "Could not connect: " + (cause == null ? e.getMessage() : cause.getMessage()),
                            "Connection", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    public ClientConnection getConnection() {
        return connection;
    }

    public boolean isConnected() {
        return connection.isConnected();
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void showLogin() {
        accountNumber = null;
        cardLayout.show(cards, "login");
    }

    public void showDashboard(String accountNumber) {
        this.accountNumber = accountNumber;
        dashboardPanel.setAccount(accountNumber, null);
        cardLayout.show(cards, "dashboard");
    }

    public void showDashboard(String accountNumber, String accountName) {
        this.accountNumber = accountNumber;
        dashboardPanel.setAccount(accountNumber, accountName);
        cardLayout.show(cards, "dashboard");
    }

    public void showDashboardCard() {
        if (accountNumber != null) dashboardPanel.refresh();
        cardLayout.show(cards, "dashboard");
    }

    public void showTransfer(boolean transfer) {
        transferPanel.configure(transfer);
        cardLayout.show(cards, "transfer");
    }

    public void showStatement() {
        statementPanel.refresh();
        cardLayout.show(cards, "statement");
    }

    public void handleCommunicationError(Exception exception) {
        Throwable cause = exception.getCause();
        String message = cause == null ? exception.getMessage() : cause.getMessage();
        if (message == null || message.isBlank()) message = "Communication error";
        JOptionPane.showMessageDialog(this, message, "Communication error",
                JOptionPane.ERROR_MESSAGE);
        connection.disconnect();
        statusLabel.setText("Disconnected");
        connectButton.setEnabled(true);
        disconnectButton.setEnabled(false);
        hostField.setEnabled(true);
        portField.setEnabled(true);
        showLogin();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Client().setVisible(true));
    }
}
