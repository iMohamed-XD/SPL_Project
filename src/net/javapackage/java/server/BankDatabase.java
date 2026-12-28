package net.javapackage.java.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import net.javapackage.java.common.Account;
import net.javapackage.java.common.Transaction;
import net.javapackage.java.common.TransactionType;

/** Loads and persists account and transaction records in pipe-delimited files. */
public class BankDatabase {
    private final Map<String, Account> accounts = new HashMap<>();
    private final List<Transaction> transactions = new ArrayList<>();
    private final Path accountsFile;
    private final Path transactionsFile;
    private int nextTransactionNumber = 1;

    public BankDatabase(Path accountsFile, Path transactionsFile) throws IOException {
        this.accountsFile = Objects.requireNonNull(accountsFile, "accountsFile");
        this.transactionsFile = Objects.requireNonNull(transactionsFile, "transactionsFile");
        loadAccounts();
        loadTransactions();
    }

    public synchronized int getTransactionCount() {
        return transactions.size();
    }

    public synchronized int getAccountCount() {
        return accounts.size();
    }
    private void loadAccounts() throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(accountsFile)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] fields = line.split("\\|", -1);
                if (fields.length != 6) throw invalidRow(accountsFile, lineNumber);
                try {
                    Account account = new Account(fields[0], fields[1], new BigDecimal(fields[2]),
                            fields[3], LocalDate.parse(fields[4]), fields[5]);
                    if (account.getAccountNumber().isBlank() || accounts.putIfAbsent(account.getAccountNumber(), account) != null) {
                        throw invalidRow(accountsFile, lineNumber);
                    }
                } catch (RuntimeException e) {
                    throw invalidRow(accountsFile, lineNumber, e);
                }
            }
        }
    }

    private void loadTransactions() throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(transactionsFile)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] fields = line.split("\\|", -1);
                if (fields.length != 6) throw invalidRow(transactionsFile, lineNumber);
                try {
                    Transaction transaction = new Transaction(
                        Integer.parseInt(fields[0]),
                        fields[1],
                        fields[2].isBlank() ? null : fields[2],
                        new BigDecimal(fields[3]),
                        LocalDate.parse(fields[4]),
                        TransactionType.valueOf(fields[5].trim().toUpperCase())
                    );
                    if (transaction.getTransactionNumber() <= 0 || transaction.getAmount().signum() <= 0) {
                        throw invalidRow(transactionsFile, lineNumber);
                    }
                    transactions.add(transaction);
                    nextTransactionNumber = Math.max(nextTransactionNumber,
                            transaction.getTransactionNumber() + 1);
                } catch (RuntimeException e) {
                    throw invalidRow(transactionsFile, lineNumber, e);
                }
            }
        }
    }

    public synchronized Account copyAccount(String accountNumber) {
        Account account = accounts.get(accountNumber);
        if (account == null) {
            throw new IllegalArgumentException("Account not found");
        }
        return new Account(
            account.getFullName(),
            account.getAccountNumber(),
            account.getBalance(),
            account.getCurrency(),
            account.getDate(),
            account.getPIN()
        );
    }

    public void validateAmount(BigDecimal amount){
        if(amount == null || amount.signum() <= 0){
            throw new IllegalArgumentException("Invalid amount");
        }
    }

    public synchronized void deposit(String accountNumber, BigDecimal amount) throws IOException {
        validateAmount(amount);
        Account oldAccount = accounts.get(accountNumber);
        if (oldAccount == null) {
            throw new IllegalArgumentException("Account not found");
        }
        Account updated = accountWithBalance(oldAccount, oldAccount.getBalance().add(amount));
        Transaction transaction = new Transaction(nextTransactionNumber, null, accountNumber,
                amount, LocalDate.now(), TransactionType.DEPOSIT);
        commitFinancialChange(Map.of(accountNumber, oldAccount), Map.of(accountNumber, updated), transaction);
    }

    public synchronized void withdraw(String accountNumber, BigDecimal amount) throws IOException {
        validateAmount(amount);
        Account oldAccount = accounts.get(accountNumber);
        if (oldAccount == null) {
            throw new IllegalArgumentException("Account not found");
        }
        BigDecimal balance = oldAccount.getBalance();
        if (balance.compareTo(amount) < 0) {
            throw new IllegalArgumentException("Insufficient funds");
        }
        Account updated = accountWithBalance(oldAccount, balance.subtract(amount));
        Transaction transaction = new Transaction(nextTransactionNumber, accountNumber, null,
                amount, LocalDate.now(), TransactionType.WITHDRAWAL);
        commitFinancialChange(Map.of(accountNumber, oldAccount), Map.of(accountNumber, updated), transaction);
    }

    public synchronized void transfer(String sourceAccountNumber, String destinationAccountNumber, BigDecimal amount) throws IOException {
        validateAmount(amount);
        Account oldSourceAccount = accounts.get(sourceAccountNumber);
        Account oldDestinationAccount = accounts.get(destinationAccountNumber);
        if (oldSourceAccount == null || oldDestinationAccount == null) {
            throw new IllegalArgumentException("Account(s) not found");
        }
        if (sourceAccountNumber.equals(destinationAccountNumber)) {
            throw new IllegalArgumentException("Source and destination accounts cannot be the same");
        }
        BigDecimal sourceBalance = oldSourceAccount.getBalance();
        BigDecimal destinationBalance = oldDestinationAccount.getBalance();

        if (sourceBalance.compareTo(amount) < 0) {
            throw new IllegalArgumentException("Insufficient funds");
        }
        Account updatedSource = accountWithBalance(oldSourceAccount, sourceBalance.subtract(amount));
        Account updatedDestination = accountWithBalance(oldDestinationAccount, destinationBalance.add(amount));
        Transaction transaction = new Transaction(nextTransactionNumber, sourceAccountNumber,
                destinationAccountNumber, amount, LocalDate.now(), TransactionType.TRANSFER);
        commitFinancialChange(
                Map.of(sourceAccountNumber, oldSourceAccount, destinationAccountNumber, oldDestinationAccount),
                Map.of(sourceAccountNumber, updatedSource, destinationAccountNumber, updatedDestination),
                transaction);
    }

    private static Account accountWithBalance(Account account, BigDecimal balance) {
        return new Account(account.getFullName(), account.getAccountNumber(), balance,
                account.getCurrency(), account.getDate(), account.getPIN());
    }

    private void commitFinancialChange(Map<String, Account> previousAccounts,
            Map<String, Account> updatedAccounts, Transaction transaction) throws IOException {
        byte[] accountsBefore = Files.readAllBytes(accountsFile);
        byte[] transactionsBefore = Files.readAllBytes(transactionsFile);
        accounts.putAll(updatedAccounts);
        transactions.add(transaction);
        try {
            saveAccounts();
            saveTransactions();
            nextTransactionNumber++;
        } catch (IOException failure) {
            accounts.putAll(previousAccounts);
            transactions.remove(transaction);
            try {
                Files.write(accountsFile, accountsBefore);
            } catch (IOException rollbackFailure) {
                failure.addSuppressed(rollbackFailure);
            }
            try {
                Files.write(transactionsFile, transactionsBefore);
            } catch (IOException rollbackFailure) {
                failure.addSuppressed(rollbackFailure);
            }
            throw failure;
        }
    }

    public synchronized Account findAccount(String accountNumber) {
        return accounts.get(accountNumber);
    }

    public synchronized List<Account> getAllAccounts() {
        return new ArrayList<>(accounts.values());
    }

    public synchronized boolean addAccount(Account account) throws IOException {
        Objects.requireNonNull(account, "account");
        if (account.getAccountNumber() == null || account.getAccountNumber().isBlank()
                || accounts.containsKey(account.getAccountNumber())) return false;
        accounts.put(account.getAccountNumber(), account);
        try { saveAccounts(); } catch (IOException e) { accounts.remove(account.getAccountNumber()); throw e; }
        return true;
    }

    /** Replaces the stored account with the same account number. */
    public synchronized boolean updateAccount(Account account) throws IOException {
        Objects.requireNonNull(account, "account");
        if (!accounts.containsKey(account.getAccountNumber())) return false;
        Account previous = accounts.put(account.getAccountNumber(), account);
        try { saveAccounts(); } catch (IOException e) { accounts.put(previous.getAccountNumber(), previous); throw e; }
        return true;
    }

    public synchronized boolean removeAccount(String accountNumber) throws IOException {
        Account removed = accounts.remove(accountNumber);
        if (removed == null) return false;
        try { saveAccounts(); } catch (IOException e) { accounts.put(accountNumber, removed); throw e; }
        return true;
    }

    public synchronized List<Transaction> findTransactionsForAccount(String accountNumber) {
        List<Transaction> result = new ArrayList<>();
        for (Transaction transaction : transactions) {
            if (accountNumber.equals(transaction.getCreditAccountNumber())
                    || accountNumber.equals(transaction.getDepositAccountNumber())) result.add(transaction);
        }
        return result;
    }

    public synchronized List<Transaction> getAllTransactions() {
        return new ArrayList<>(transactions);
    }

    public synchronized void addTransaction(Transaction transaction) throws IOException {
        Objects.requireNonNull(transaction, "transaction");
        if (transaction.getTransactionNumber() <= 0 || transaction.getAmount() == null
                || transaction.getAmount().signum() <= 0) throw new IllegalArgumentException("Invalid transaction");
        for (Transaction existing : transactions) {
            if (existing.getTransactionNumber() == transaction.getTransactionNumber())
                throw new IllegalArgumentException("Transaction number already exists");
        }
        transactions.add(transaction);
        try {
            saveTransactions();
            nextTransactionNumber = Math.max(nextTransactionNumber, transaction.getTransactionNumber() + 1);
        } catch (IOException e) {
            transactions.remove(transaction);
            throw e;
        }
    }

    public synchronized int nextTransactionNumber() {
        int max = 0;
        for (Transaction transaction : transactions) {
            max = Math.max(max, transaction.getTransactionNumber());
        }
        return max + 1;
    }

    /** Applies a balance change and records it as one protected database operation. */
    public synchronized void commitBalanceChange(Account updatedAccount, Transaction transaction) throws IOException {
        Objects.requireNonNull(updatedAccount, "updatedAccount");
        Objects.requireNonNull(transaction, "transaction");
        Account previous = accounts.put(updatedAccount.getAccountNumber(), updatedAccount);
        transactions.add(transaction);
        try {
            saveAccounts();
            saveTransactions();
        } catch (IOException e) {
            if (previous == null) {
                accounts.remove(updatedAccount.getAccountNumber());
            } else {
                accounts.put(updatedAccount.getAccountNumber(), previous);
            }
            transactions.remove(transaction);
            throw e;
        }
    }

    /** Applies both sides of a transfer and records it as one protected database operation. */
    public synchronized void commitTransfer(Account updatedSource, Account updatedDestination,
                                             Transaction transaction) throws IOException {
        Objects.requireNonNull(updatedSource, "updatedSource");
        Objects.requireNonNull(updatedDestination, "updatedDestination");
        Objects.requireNonNull(transaction, "transaction");
        Account previousSource = accounts.put(updatedSource.getAccountNumber(), updatedSource);
        Account previousDestination = accounts.put(updatedDestination.getAccountNumber(), updatedDestination);
        transactions.add(transaction);
        try {
            saveAccounts();
            saveTransactions();
        } catch (IOException e) {
            if (previousSource == null) accounts.remove(updatedSource.getAccountNumber());
            else accounts.put(updatedSource.getAccountNumber(), previousSource);
            if (previousDestination == null) accounts.remove(updatedDestination.getAccountNumber());
            else accounts.put(updatedDestination.getAccountNumber(), previousDestination);
            transactions.remove(transaction);
            throw e;
        }
    }

    private void saveAccounts() throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add("# fullName|accountNumber|balance|currency|openDate|pin");
        for (Account a : accounts.values()) {
            requireNoDelimiter(a.getFullName()); requireNoDelimiter(a.getAccountNumber());
            requireNoDelimiter(a.getCurrency()); requireNoDelimiter(a.getPIN());
            lines.add(String.join("|",
            a.getFullName(),
            a.getAccountNumber(),
            a.getBalance().toPlainString(),
            a.getCurrency(),
            a.getDate().toString(),
            a.getPIN()));
        }
        writeAtomically(accountsFile, lines);
    }

    private void saveTransactions() throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add("# transactionNumber|creditAccountNumber|depositAccountNumber|amount|date|type");
        for (Transaction t : transactions) {
            requireNoDelimiter(t.getCreditAccountNumber());
            if (t.getDepositAccountNumber() != null) {
                requireNoDelimiter(t.getDepositAccountNumber());
            }
            lines.add(String.join("|",
                    String.valueOf(t.getTransactionNumber()),
                    t.getCreditAccountNumber(),
                    t.getDepositAccountNumber() == null ? "" : t.getDepositAccountNumber(),
                    t.getAmount().toPlainString(),
                    t.getDate().toString(),
                    t.getType().name()));
        }
        writeAtomically(transactionsFile, lines);
    }

    private static void writeAtomically(Path file, List<String> lines) throws IOException {
        Path absolute = file.toAbsolutePath();
        Path parent = absolute.getParent();
        if (parent != null) Files.createDirectories(parent);
        Path temp = Files.createTempFile(parent, absolute.getFileName().toString(), ".tmp");
        try {
            Files.write(temp, lines);
            try { Files.move(temp, absolute, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temp, absolute, StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temp); }
    }

    private static void requireNoDelimiter(String value) {
        if (value == null || value.contains("|")) throw new IllegalArgumentException("Fields must be non-null and cannot contain '|'");
    }

    private static IOException invalidRow(Path file, int line) {
        return new IOException("Invalid data in " + file + " at line " + line);
    }

    private static IOException invalidRow(Path file, int line, Exception cause) {
        return new IOException("Invalid data in " + file + " at line " + line, cause);
    }
}
