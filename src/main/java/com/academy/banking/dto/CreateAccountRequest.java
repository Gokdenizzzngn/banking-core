package com.academy.banking.dto;

import jakarta.validation.constraints.*;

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
        @Digits(
                integer = 17,
                fraction = 2,
                message = "Hesap bakiyesi en fazla 17 tam ve 2 ondalık basamaklı olmalıdır."
        )
        BigDecimal initialBalance
) {
}