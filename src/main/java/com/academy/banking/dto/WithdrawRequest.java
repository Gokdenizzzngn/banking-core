package com.academy.banking.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record WithdrawRequest(

        @NotNull(message = "Çekilecek tutar zorunludur.")
        @DecimalMin(
                value = "0.01",
                message = "Çekilecek tutar en az 0.01 olmalıdır."
        )
        BigDecimal amount

) {
}