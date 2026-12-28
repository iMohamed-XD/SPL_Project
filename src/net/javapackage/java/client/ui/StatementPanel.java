package net.javapackage.java.client.ui;

import java.awt.BorderLayout;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

import net.javapackage.java.client.Client;
import net.javapackage.java.common.Request;
import net.javapackage.java.common.Response;
import net.javapackage.java.common.Transaction;

public class StatementPanel extends JPanel {
    private final Client client;
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"Number", "Date", "Type", "Amount", "Related Account"}, 0);
    private final JTable table = new JTable(tableModel);

    public StatementPanel(Client client) {
        this.client = client;
        setLayout(new BorderLayout());
        add(new JScrollPane(table), BorderLayout.CENTER);
        JButton backButton = new JButton("Back");
        JPanel buttons = new JPanel();
        JButton refreshButton = new JButton("Refresh");
        buttons.add(refreshButton);
        buttons.add(backButton);
        add(buttons, BorderLayout.SOUTH);
        refreshButton.addActionListener(event -> refresh());
        backButton.addActionListener(event -> client.showDashboardCard());
    }

    public void refresh() {
        SwingWorker<Response, Void> worker = new SwingWorker<Response, Void>() {
            @Override
            protected Response doInBackground() throws Exception {
                Request request = new Request(Request.GET_STATEMENT);
                request.setAccountNumber(client.getAccountNumber());
                return client.getConnection().send(request);
            }

            @Override
            protected void done() {
                try {
                    Response response = get();
                    tableModel.setRowCount(0);
                    if (response.isSuccess()) {
                        for (Transaction transaction : response.getTransactions()) {
                            String related = transaction.getDepositAccountNumber();
                            if (related == null) related = "-";
                            tableModel.addRow(new Object[]{
                                    transaction.getTransactionNumber(),
                                    transaction.getDate(),
                                    transaction.getType(),
                                    transaction.getAmount().toPlainString(),
                                    related
                            });
                        }
                    }
                } catch (Exception e) {
                    client.handleCommunicationError(e);
                }
            }
        };
        worker.execute();
    }
}
