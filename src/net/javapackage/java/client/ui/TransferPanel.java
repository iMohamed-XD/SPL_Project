package net.javapackage.java.client.ui;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

import net.javapackage.java.client.Client;
import net.javapackage.java.common.Request;
import net.javapackage.java.common.Response;

public class TransferPanel extends JPanel {
    private final Client client;
    private final JTextField destinationField = new JTextField(12);
    private final JTextField amountField = new JTextField(12);
    private final JLabel destinationLabel = new JLabel("Destination account:");
    private final JButton submitButton = new JButton();
    private final JButton backButton = new JButton("Back");
    private boolean transferMode;

    public TransferPanel(Client client) {
        this.client = client;
        setLayout(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(8, 8, 8, 8);
        constraints.gridx = 0;
        constraints.gridy = 0;
        add(destinationLabel, constraints);
        constraints.gridx = 1;
        add(destinationField, constraints);
        constraints.gridx = 0;
        constraints.gridy = 1;
        add(new JLabel("Amount:"), constraints);
        constraints.gridx = 1;
        add(amountField, constraints);
        constraints.gridx = 1;
        constraints.gridy = 2;
        add(submitButton, constraints);
        constraints.gridy = 3;
        add(backButton, constraints);
        backButton.addActionListener(event -> client.showDashboardCard());
        submitButton.addActionListener(event -> submit(transferMode));
    }

    public void configure(boolean transfer) {
        transferMode = transfer;
        destinationField.setVisible(transfer);
        destinationLabel.setVisible(transfer);
        if (transfer) {
            submitButton.setText("Transfer");
        } else {
            submitButton.setText("Withdraw");
        }
        amountField.setText("");
        destinationField.setText("");
    }

    private void submit(boolean transfer) {
        BigDecimal amount;
        try {
            amount = new BigDecimal(amountField.getText().trim());
            if (amount.compareTo(BigDecimal.ZERO) <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Enter a positive amount",
                    "Invalid amount", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (transfer && destinationField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Destination account is required",
                    "Invalid destination", JOptionPane.WARNING_MESSAGE);
            return;
        }
        submitButton.setEnabled(false);
        SwingWorker<Response, Void> worker = new SwingWorker<Response, Void>() {
            @Override
            protected Response doInBackground() throws Exception {
                Request request = new Request(transfer ? Request.TRANSFER : Request.WITHDRAW);
                request.setAccountNumber(client.getAccountNumber());
                request.setAmount(amount);
                if (transfer) request.setDestinationAccountNumber(destinationField.getText().trim());
                return client.getConnection().send(request);
            }

            @Override
            protected void done() {
                submitButton.setEnabled(true);
                try {
                    Response response = get();
                    if (response.isSuccess()) {
                        JOptionPane.showMessageDialog(TransferPanel.this, response.getMessage()
                                + (response.getBalance() == null ? "" : "\nBalance: " + response.getBalance().toPlainString()));
                        client.showDashboardCard();
                    } else {
                        JOptionPane.showMessageDialog(TransferPanel.this, response.getMessage(),
                                "Operation failed", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (Exception e) {
                    client.handleCommunicationError(e);
                }
            }
        };
        worker.execute();
    }
}
