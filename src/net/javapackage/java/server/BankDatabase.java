package net.javapackage.java.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;

import net.javapackage.java.common.Account;
import net.javapackage.java.common.Transaction;
import net.javapackage.java.common.TransactionType;

public class BankDatabase {
    private final Map<String, Account> accounts = new HashMap<>();
    private final List<Transaction> transactions = new ArrayList<>();

    public BankDatabase(Path accountsFile, Path transactionsFile)
            throws IOException {
        loadAccounts(accountsFile);
        loadTransactions(transactionsFile);
    }

    public void loadAccounts(Path file) throws IOException{
        try(BufferedReader reader = Files.newBufferedReader(file)){
            String line;

            while((line = reader.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")){
                    continue;
                }
                String[] fields = line.split("\\|", -1);
                if(fields.length != 6){
                    throw new IOException("Invalid account row" + line);
                }

                Account account = new Account(
                    fields[0], // fullName
                    fields[1], // accountNumber
                    new BigDecimal(fields[2]),
                    fields[3], // currency
                    LocalDate.parse(fields[4]), // date
                    fields[5] // PIN
                );

                accounts.put(account.getAccountNumber(), account);
            }
        }
    }

    public Account findAccount(String accountNumber){
        return accounts.get(accountNumber);
    }

    public void loadTransactions(Path file) throws IOException{
        try(BufferedReader reader = Files.newBufferedReader(file)){
            String line;

            while((line = reader.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")){
                    continue;
                }
                String[] fields = line.split("\\|", -1);
                if(fields.length != 6){
                    throw new IOException("Invalid account row" + line);
                }
                TransactionType type = TransactionType.valueOf(fields[5].trim().toUpperCase());
                Transaction transaction = new Transaction(
                    fields[0], // credit account
                    fields[1].isBlank() ? null : fields[1], // Dopsite account
                    Integer.parseInt(fields[2]), // transaction number
                    new BigDecimal(fields[3]), // amount
                    LocalDate.parse(fields[4]), // date
                    type // type
                );

                transactions.add(transaction);
            }
        }
    }

    public List<Transaction> findTransactionsForAccount(String accountNumber) {
        List<Transaction> result = new ArrayList<>();

        for(Transaction transaction : transactions){
            boolean isCreaditAccount = transaction.getCreditAccountNumber().equals(accountNumber);

            boolean isDepositAccount = transaction.getDepositAccountNumber().equals(accountNumber);

            if(isCreaditAccount || isDepositAccount) {
                result.add(transaction);
            }
        }

        return result;
    }
}
