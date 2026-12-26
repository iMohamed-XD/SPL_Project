package net.javapackage.java.server;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

import net.javapackage.java.common.Account;
import net.javapackage.java.common.Transaction;

public class BankService {
    private final BankDatabase db;
    public BankService(BankDatabase bankDatabase) {
        this.db = bankDatabase;
    }

    private Account getAccount(String accountNumber){
        return db.findAccount(accountNumber);
    }


    public Boolean authenticate(String accountNumber, String PIN){
        boolean isAuthenticated = false;
        Account account = getAccount(accountNumber);
        if(account == null){
            throw new IllegalArgumentException("Account not found");
        }
        if(account.getPIN().equals(PIN)){
            isAuthenticated = true;
        }
        return isAuthenticated;
    }

    public List<Transaction> getTransactions(String accountNumber){
        Account account = getAccount(accountNumber);
        if(account == null){
            throw new IllegalArgumentException("Account not found");
        }
        return db.findTransactionsForAccount(accountNumber);
    }

    public void withdraw(String accountNumber, BigDecimal amount) throws IOException{
        db.withdraw(accountNumber, amount);

    }

    public void deposit(String accountNumber, BigDecimal amount) throws IOException{
        db.deposit(accountNumber, amount);
    }

    public void transfer(String sourceAccountNumber, String destinationAccountNumber, BigDecimal amount) throws IOException{
        db.transfer(sourceAccountNumber, destinationAccountNumber, amount);
    }
}
