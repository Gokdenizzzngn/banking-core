package com.academy.banking.exception;

import java.util.UUID;

public class IdempotencyConflictException extends RuntimeException {

    public IdempotencyConflictException(UUID idempotencyKey) {
        super("Bu anahtar farklı bir transfer için kullanılmış: " + idempotencyKey);
    }
}