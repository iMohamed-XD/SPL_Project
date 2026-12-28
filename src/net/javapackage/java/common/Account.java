package net.javapackage.java.common;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.io.Serializable;

public class Account implements Serializable {
    private static final long serialVersionUID = 1L;
    private String fullName;
    private String accountNumber;
    private BigDecimal balance;
    private String currency;
    private LocalDate date;
    private String PIN;


    public Account(String fullName, String accountNumber, BigDecimal balance, String currency, LocalDate date, String PIN) {
        this.fullName = fullName;
        this.accountNumber = accountNumber;
        this.balance = balance;
        this.currency = currency;
        this.date = date;
        this.PIN = PIN;
    }

    public String getFullName() {
        return this.fullName;
    }

    public void setFullName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Full name cannot be blank");
        }
        this.fullName = fullName;
    }

    public String getAccountNumber() {
        return this.accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        if (accountNumber == null || accountNumber.isBlank()){
            throw new IllegalArgumentException("account number cannot be blank");
        }
        this.accountNumber = accountNumber;
    }

    public BigDecimal getBalance() {
        return this.balance;
    }

    public void setBalance(BigDecimal balance) {
        if (balance == null) {
            throw new IllegalArgumentException("Balance cannot be null");
        }
        this.balance = balance;
    }

    public String getCurrency() {
        return this.currency;
    }

    public void setCurrency(String currency) {
        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException("Currency cannot be blank");
        }
        this.currency = currency;
    }

    public LocalDate getDate() {
        return this.date;
    }

    public void setDate(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("Date cannot be null");
        }
        this.date = date;
    }

    public String getPIN(){
        return this.PIN;
    }

    public void setPIN(String PIN){
        if (PIN == null || PIN.isBlank()) {
            throw new IllegalArgumentException("PIN cannot be blank");
        }
        this.PIN = PIN;
    }
}
