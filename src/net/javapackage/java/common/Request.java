package net.javapackage.java.common;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

public class Request implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final String LOGIN = "LOGIN";
    public static final String GET_BALANCE = "GET_BALANCE";
    public static final String WITHDRAW = "WITHDRAW";
    public static final String TRANSFER = "TRANSFER";
    public static final String GET_STATEMENT = "GET_STATEMENT";

    private String action;
    private String accountNumber;
    private String pin;
    private String destinationAccountNumber;
    private BigDecimal amount;
    private String fullName;
    private String currency;
    private LocalDate openDate;

    public Request(String action) {
        this.action = action;
    }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getAccountNumber() { return accountNumber; }
    public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }
    public String getPin() { return pin; }
    public void setPin(String pin) { this.pin = pin; }
    public String getDestinationAccountNumber() { return destinationAccountNumber; }
    public void setDestinationAccountNumber(String destinationAccountNumber) { this.destinationAccountNumber = destinationAccountNumber; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public LocalDate getOpenDate() { return openDate; }
    public void setOpenDate(LocalDate openDate) { this.openDate = openDate; }
}
