package com.academy.banking.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record DepositRequest(

        @NotNull(message = "Yatırılacak tutar zorunludur.")
        @DecimalMin(
                value = "0.01",
                message = "Yatırılacak tutar en az 0.01 olmalıdır."
        )
        @Digits(
                integer = 17,
                fraction = 2,
                message = "Yatırılacak tutar en fazla 17 tam ve 2 ondalık basamak içerebilir."
        )
        BigDecimal amount

) {
}