package net.javapackage.java.server;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.javapackage.java.common.Account;
import net.javapackage.java.common.Response;
import net.javapackage.java.common.Transaction;
import net.javapackage.java.common.TransactionType;

public class BankService {
    private final BankDatabase database;

    public BankService(BankDatabase database) {
        this.database = database;
    }

    public synchronized Response login(String accountNumber, String pin) {
        Account account = database.findAccount(accountNumber);
        if (account == null) return new Response(false, "Account number not found");
        if (pin == null || !pin.equals(account.getPIN())) return new Response(false, "Invalid PIN");
        Response response = new Response(true, "Login successful");
        response.setAccountName(account.getFullName());
        response.setBalance(account.getBalance());
        return response;
    }

    public synchronized Response getBalance(String accountNumber) {
        Account account = database.findAccount(accountNumber);
        if (account == null) return new Response(false, "Account not found");
        Response response = new Response(true, "Balance retrieved");
        response.setBalance(account.getBalance());
        return response;
    }

    public synchronized Response withdraw(String accountNumber, BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0)
            return new Response(false, "Amount must be positive");
        Account account = database.findAccount(accountNumber);
        if (account == null) return new Response(false, "Account not found");
        if (account.getBalance().compareTo(amount) < 0)
            return new Response(false, "Insufficient funds");

        Account updated = copyAccount(account);
        updated.setBalance(account.getBalance().subtract(amount));
        Transaction transaction = new Transaction(
                database.nextTransactionNumber(),
                accountNumber,
                null,
                amount,
                LocalDate.now(),
                TransactionType.WITHDRAWAL);
        try {
            database.commitBalanceChange(updated, transaction);
            Response response = new Response(true, "Withdrawal successful");
            response.setBalance(updated.getBalance());
            return response;
        } catch (IOException | RuntimeException e) {
            return new Response(false, "Could not save withdrawal: " + safeMessage(e));
        }
    }

    public synchronized Response transfer(String sourceAccountNumber, String destinationAccountNumber,
                                          BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0)
            return new Response(false, "Amount must be positive");
        if (destinationAccountNumber == null || destinationAccountNumber.isBlank())
            return new Response(false, "Destination account is required");
        if (sourceAccountNumber.equals(destinationAccountNumber))
            return new Response(false, "Cannot transfer to the same account");

        Account source = database.findAccount(sourceAccountNumber);
        if (source == null) return new Response(false, "Source account not found");
        Account destination = database.findAccount(destinationAccountNumber);
        if (destination == null) return new Response(false, "Destination account not found");
        if (source.getBalance().compareTo(amount) < 0)
            return new Response(false, "Insufficient funds");

        Account updatedSource = copyAccount(source);
        Account updatedDestination = copyAccount(destination);
        updatedSource.setBalance(source.getBalance().subtract(amount));
        updatedDestination.setBalance(destination.getBalance().add(amount));
        Transaction transaction = new Transaction(
                database.nextTransactionNumber(),
                sourceAccountNumber,
                destinationAccountNumber,
                amount,
                LocalDate.now(),
                TransactionType.TRANSFER);
        try {
            database.commitTransfer(updatedSource, updatedDestination, transaction);
            Response response = new Response(true, "Transfer successful");
            response.setBalance(updatedSource.getBalance());
            return response;
        } catch (IOException | RuntimeException e) {
            return new Response(false, "Could not save transfer: " + safeMessage(e));
        }
    }

    public synchronized Response getStatement(String accountNumber) {
        if (database.findAccount(accountNumber) == null)
            return new Response(false, "Account not found");
        List<Transaction> transactions = new ArrayList<>(database.findTransactionsForAccount(accountNumber));
        transactions.sort(Comparator
                .comparingInt(Transaction::getTransactionNumber)
                .reversed());
        if (transactions.size() > 3) transactions = transactions.subList(0, 3);
        Response response = new Response(true, "Statement retrieved");
        response.setTransactions(transactions);
        return response;
    }

    public synchronized Response addAccount(Account account) {
        try {
            if (account == null) return new Response(false, "Account details are required");
            boolean added = database.addAccount(account);
            return added ? new Response(true, "Account added")
                    : new Response(false, "Account number already exists");
        } catch (IOException | RuntimeException e) {
            return new Response(false, "Could not add account: " + safeMessage(e));
        }
    }

    public synchronized Response updateAccount(Account account) {
        try {
            if (account == null) return new Response(false, "Account details are required");
            boolean updated = database.updateAccount(account);
            return updated ? new Response(true, "Account updated")
                    : new Response(false, "Account not found");
        } catch (IOException | RuntimeException e) {
            return new Response(false, "Could not update account: " + safeMessage(e));
        }
    }

    public synchronized Response removeAccount(String accountNumber) {
        try {
            boolean removed = database.removeAccount(accountNumber);
            return removed ? new Response(true, "Account removed")
                    : new Response(false, "Account not found");
        } catch (IOException | RuntimeException e) {
            return new Response(false, "Could not remove account: " + safeMessage(e));
        }
    }

    public synchronized List<Account> getAllAccounts() {
        return database.getAllAccounts();
    }

    private static Account copyAccount(Account account) {
        return new Account(
                account.getFullName(),
                account.getAccountNumber(),
                account.getBalance(),
                account.getCurrency(),
                account.getDate(),
                account.getPIN());
    }

    private static String safeMessage(Exception exception) {
        String message = exception.getMessage();
        return message == null || message.isBlank() ? "Unexpected error" : message;
    }
}
