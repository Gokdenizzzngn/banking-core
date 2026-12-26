package com.academy.banking.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateAccountRequest(

        @NotBlank(message = "Hesap numarası boş olamaz.")
        @Size(max = 20, message = "Hesap numarası en fazla 20 karakter olabilir.")
        String accountNumber,

        @NotBlank(message = "Hesap sahibi boş olamaz.")
        @Size(max = 100, message = "Hesap sahibi en fazla 100 karakter olabilir.")
        String ownerName,

        @NotNull(message = "Başlangıç bakiyesi zorunludur.")
        @DecimalMin(value = "0.00", message = "Başlangıç bakiyesi negatif olamaz.")
        BigDecimal initialBalance
) {
}