package com.academy.banking.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record TransferRequest(

        @NotBlank(message = "Gönderen hesap numarası zorunludur.")
        String senderAccountNumber,

        @NotBlank(message = "Alıcı hesap numarası zorunludur.")
        String receiverAccountNumber,

        @NotNull(message = "Transfer tutarı zorunludur.")
        @DecimalMin(
                value = "0.01",
                message = "Transfer tutarı en az 0.01 olmalıdır."
        )
        @Digits(
                integer = 17,
                fraction = 2,
                message = "Transfer tutarı en fazla 17 tam ve 2 ondalık basamak içerebilir."
        )
        BigDecimal amount

) {
}