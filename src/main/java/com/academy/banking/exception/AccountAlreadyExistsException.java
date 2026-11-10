package com.academy.banking.exception;

public class AccountAlreadyExistsException
        extends RuntimeException {

    public AccountAlreadyExistsException(String accountNumber) {
        super("Bu hesap numarası zaten kullanılıyor: "
                + accountNumber);
    }
}