package net.javapackage.java.client.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;

import net.javapackage.java.client.Client;
import net.javapackage.java.common.Request;
import net.javapackage.java.common.Response;

public class DashboardPanel extends JPanel {
    private final Client client;
    private final JLabel balanceLabel = new JLabel("Balance: --");
    private final JLabel nameLabel = new JLabel();
    private String accountNumber;

    public DashboardPanel(Client client) {
        this.client = client;
        setLayout(new BorderLayout(10, 10));
        JPanel accountPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        accountPanel.add(nameLabel);
        accountPanel.add(balanceLabel);
        add(accountPanel, BorderLayout.NORTH);

        JPanel actions = new JPanel(new FlowLayout());
        JButton refreshButton = new JButton("Refresh Balance");
        JButton withdrawButton = new JButton("Withdraw");
        JButton transferButton = new JButton("Transfer / Charge");
        JButton statementButton = new JButton("Statement");
        JButton logoutButton = new JButton("Logout");
        actions.add(refreshButton);
        actions.add(withdrawButton);
        actions.add(transferButton);
        actions.add(statementButton);
        actions.add(logoutButton);
        add(actions, BorderLayout.CENTER);

        refreshButton.addActionListener(event -> refresh());
        withdrawButton.addActionListener(event -> client.showTransfer(false));
        transferButton.addActionListener(event -> client.showTransfer(true));
        statementButton.addActionListener(event -> client.showStatement());
        logoutButton.addActionListener(event -> client.showLogin());
    }

    public void setAccount(String accountNumber, String name) {
        this.accountNumber = accountNumber;
        nameLabel.setText("Account: " + accountNumber
                + (name == null || name.isBlank() ? "" : "  |  " + name));
        refresh();
    }

    public void refresh() {
        if (accountNumber == null) return;
        SwingWorker<Response, Void> worker = new SwingWorker<Response, Void>() {
            @Override
            protected Response doInBackground() throws Exception {
                Request request = new Request(Request.GET_BALANCE);
                request.setAccountNumber(accountNumber);
                return client.getConnection().send(request);
            }

            @Override
            protected void done() {
                try {
                    Response response = get();
                    if (response.isSuccess() && response.getBalance() != null)
                        balanceLabel.setText("Balance: " + response.getBalance().toPlainString());
                } catch (Exception e) {
                    client.handleCommunicationError(e);
                }
            }
        };
        worker.execute();
    }
}
