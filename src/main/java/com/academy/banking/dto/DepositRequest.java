package com.academy.banking.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record DepositRequest(

        @NotNull(message = "Yatırılacak tutar zorunludur.")
        @DecimalMin(
                value = "0.01",
                message = "Yatırılacak tutar en az 0.01 olmalıdır."
        )
        BigDecimal amount

) {
}