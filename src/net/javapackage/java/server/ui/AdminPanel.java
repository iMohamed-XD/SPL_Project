package net.javapackage.java.server.ui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import net.javapackage.java.common.Account;
import net.javapackage.java.common.Response;
import net.javapackage.java.server.BankService;

public class AdminPanel extends JPanel {
    private final BankService service;
    private final JTextField nameField = new JTextField(16);
    private final JTextField accountField = new JTextField(10);
    private final JTextField balanceField = new JTextField(10);
    private final JTextField currencyField = new JTextField(6);
    private final JTextField dateField = new JTextField(10);
    private final JTextField pinField = new JTextField(6);
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"Name", "Account", "Balance", "Currency", "Open Date"}, 0);
    private final JTable table = new JTable(tableModel);

    public AdminPanel(BankService service) {
        this.service = service;
        setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(3, 4, 6, 6));
        form.add(new JLabel("Full name"));
        form.add(nameField);
        form.add(new JLabel("Account"));
        form.add(accountField);
        form.add(new JLabel("Balance"));
        form.add(balanceField);
        form.add(new JLabel("Currency"));
        form.add(currencyField);
        form.add(new JLabel("Open date"));
        form.add(dateField);
        form.add(new JLabel("PIN"));
        form.add(pinField);

        JPanel buttons = new JPanel();
        JButton addButton = new JButton("Add");
        JButton updateButton = new JButton("Update");
        JButton removeButton = new JButton("Remove");
        JButton refreshButton = new JButton("Refresh");
        buttons.add(addButton);
        buttons.add(updateButton);
        buttons.add(removeButton);
        buttons.add(refreshButton);

        add(form, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);

        addButton.addActionListener(event -> addAccount());
        updateButton.addActionListener(event -> updateAccount());
        removeButton.addActionListener(event -> removeAccount());
        refreshButton.addActionListener(event -> refresh());
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) loadSelectedAccount();
        });
        refresh();
    }

    private void addAccount() {
        try {
            Account account = readAccount();
            showResult(service.addAccount(account));
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void updateAccount() {
        try {
            Account account = readAccount();
            showResult(service.updateAccount(account));
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void removeAccount() {
        String accountNumber = accountField.getText().trim();
        if (accountNumber.isEmpty()) {
            showError("Account number is required");
            return;
        }
        showResult(service.removeAccount(accountNumber));
    }

    private Account readAccount() {
        String name = nameField.getText().trim();
        String accountNumber = accountField.getText().trim();
        String currency = currencyField.getText().trim();
        String pin = pinField.getText().trim();
        if (name.isEmpty() || accountNumber.isEmpty() || currency.isEmpty() || pin.isEmpty())
            throw new IllegalArgumentException("Name, account, currency, and PIN are required");
        BigDecimal balance = new BigDecimal(balanceField.getText().trim());
        if (balance.compareTo(BigDecimal.ZERO) < 0)
            throw new IllegalArgumentException("Balance cannot be negative");
        LocalDate date = dateField.getText().trim().isEmpty()
                ? LocalDate.now()
                : LocalDate.parse(dateField.getText().trim());
        return new Account(name, accountNumber, balance, currency, date, pin);
    }

    private void loadSelectedAccount() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        nameField.setText(String.valueOf(tableModel.getValueAt(row, 0)));
        accountField.setText(String.valueOf(tableModel.getValueAt(row, 1)));
        balanceField.setText(String.valueOf(tableModel.getValueAt(row, 2)));
        currencyField.setText(String.valueOf(tableModel.getValueAt(row, 3)));
        Account account = findAccount(String.valueOf(tableModel.getValueAt(row, 1)));
        if (account != null) {
            dateField.setText(account.getDate().toString());
            pinField.setText(account.getPIN());
        }
    }

    private Account findAccount(String accountNumber) {
        for (Account account : service.getAllAccounts()) {
            if (account.getAccountNumber().equals(accountNumber)) return account;
        }
        return null;
    }

    public void refresh() {
        tableModel.setRowCount(0);
        List<Account> accounts = service.getAllAccounts();
        for (Account account : accounts) {
            tableModel.addRow(new Object[]{
                    account.getFullName(),
                    account.getAccountNumber(),
                    account.getBalance().toPlainString(),
                    account.getCurrency(),
                    account.getDate()
            });
        }
    }

    private void showResult(Response response) {
        if (response.isSuccess()) refresh();
        JOptionPane.showMessageDialog(this, response.getMessage(),
                "Admin operation", response.isSuccess()
                        ? JOptionPane.INFORMATION_MESSAGE
                        : JOptionPane.ERROR_MESSAGE);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Invalid input",
                JOptionPane.ERROR_MESSAGE);
    }
}
