package com.academy.banking.exception;

public class EmailAlreadyExistsException extends RuntimeException {

    public EmailAlreadyExistsException() {
        super("Bu e-posta zaten kullanılıyor.");
    }
}