package com.academy.banking.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record TransferResponse(
        UUID transferId,
        String senderAccountNumber,
        String receiverAccountNumber,
        BigDecimal amount,
        String status
) {
}