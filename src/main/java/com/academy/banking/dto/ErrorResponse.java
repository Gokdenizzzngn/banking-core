package com.academy.banking.dto;

public record ErrorResponse(
        String code,
        String message
) {
}