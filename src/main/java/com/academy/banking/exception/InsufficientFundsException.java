package com.academy.banking.exception;

public class InsufficientFundsException extends RuntimeException {

    public InsufficientFundsException(String accountNumber) {
        super("Yetersiz bakiye. Hesap: " + accountNumber);
    }
}