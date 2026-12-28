package net.javapackage.java.common;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.io.Serializable;

public class Transaction implements Serializable {
    private static final long serialVersionUID = 1L;
    private int transactionNumber;
    private String creditAccountNumber;
    private String depositAccountNumber; // null for a withdrawal
    private BigDecimal amount;
    private LocalDate date;
    private TransactionType type;

    public Transaction(
            int transactionNumber,
            String creditAccountNumber,
            String depositAccountNumber,
            BigDecimal amount,
            LocalDate date,
            TransactionType type) {
        this.transactionNumber = transactionNumber;
        this.creditAccountNumber = creditAccountNumber;
        this.depositAccountNumber = depositAccountNumber;
        this.amount = amount;
        this.date = date;
        this.type = type;
    }

    public String getCreditAccountNumber() {
        return this.creditAccountNumber;
    }


    public String getDepositAccountNumber() {
        return this.depositAccountNumber;
    }


    public int getTransactionNumber() {
        return this.transactionNumber;
    }


    public BigDecimal getAmount() {
        return this.amount;
    }


    public LocalDate getDate() {
        return this.date;
    }


    public TransactionType getType() {
        return this.type;
    }


    public void setCreditAccountNumber(String creditAccountNumber) {
        if (creditAccountNumber == null || creditAccountNumber.trim().isEmpty()) {
            throw new IllegalArgumentException("creditAccountNumber cannot be null or empty");
        }
        this.creditAccountNumber = creditAccountNumber;
    }


    public void setDepositAccountNumber(String depositAccountNumber) {
        this.depositAccountNumber = depositAccountNumber;
    }


    public void setTransactionNumber(int transactionNumber) {
        if (transactionNumber <= 0) {
            throw new IllegalArgumentException("transactionNumber must be positive");
        }
        this.transactionNumber = transactionNumber;
    }


    public void setAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        this.amount = amount;
    }


    public void setDate(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("date cannot be null");
        }
        this.date = date;
    }


    public void setType(TransactionType type) {
        if (type == null) {
            throw new IllegalArgumentException("type cannot be null");
        }
        this.type = type;
    }

}
