package net.javapackage.java.client.ui;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

import net.javapackage.java.client.Client;
import net.javapackage.java.common.Request;
import net.javapackage.java.common.Response;

public class LoginPanel extends JPanel {
    private final Client client;
    private final JTextField accountField = new JTextField(12);
    private final JPasswordField pinField = new JPasswordField(12);
    private final JButton loginButton = new JButton("Login");

    public LoginPanel(Client client) {
        this.client = client;
        setLayout(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(8, 8, 8, 8);
        constraints.gridx = 0;
        constraints.gridy = 0;
        add(new JLabel("Account number:"), constraints);
        constraints.gridx = 1;
        add(accountField, constraints);
        constraints.gridx = 0;
        constraints.gridy = 1;
        add(new JLabel("PIN:"), constraints);
        constraints.gridx = 1;
        add(pinField, constraints);
        constraints.gridx = 1;
        constraints.gridy = 2;
        add(loginButton, constraints);

        loginButton.addActionListener(event -> login());
        pinField.addActionListener(event -> login());
    }

    private void login() {
        String accountNumber = accountField.getText().trim();
        String pin = new String(pinField.getPassword()).trim();
        if (accountNumber.isEmpty() || pin.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Account number and PIN are required",
                    "Login", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!client.isConnected()) {
            JOptionPane.showMessageDialog(this, "Connect to the server first",
                    "Login", JOptionPane.WARNING_MESSAGE);
            return;
        }
        loginButton.setEnabled(false);
        SwingWorker<Response, Void> worker = new SwingWorker<Response, Void>() {
            @Override
            protected Response doInBackground() throws Exception {
                Request request = new Request(Request.LOGIN);
                request.setAccountNumber(accountNumber);
                request.setPin(pin);
                return client.getConnection().send(request);
            }

            @Override
            protected void done() {
                loginButton.setEnabled(true);
                try {
                    Response response = get();
                    if (response.isSuccess()) {
                        pinField.setText("");
                        client.showDashboard(accountNumber, response.getAccountName());
                    } else {
                        JOptionPane.showMessageDialog(LoginPanel.this, response.getMessage(),
                                "Login failed", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (Exception e) {
                    client.handleCommunicationError(e);
                }
            }
        };
        worker.execute();
    }
}
