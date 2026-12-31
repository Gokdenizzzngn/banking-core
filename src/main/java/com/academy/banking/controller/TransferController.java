package com.academy.banking.controller;

import com.academy.banking.dto.TransferRequest;
import com.academy.banking.dto.TransferResponse;
import com.academy.banking.service.JdbcAccountService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.sql.SQLException;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/transfers")
public class TransferController {

    private final JdbcAccountService accountService;

    public TransferController(JdbcAccountService accountService)
    {

        this.accountService = accountService;
    }

    @PostMapping
    public ResponseEntity<TransferResponse> transfer(
            @RequestHeader("Idempotency-Key") UUID idempotencyKey,
            @Valid @RequestBody TransferRequest request
    ) throws SQLException {

        UUID transferId = accountService.transfer(
                idempotencyKey,
                request.senderAccountNumber(),
                request.receiverAccountNumber(),
                request.amount()
        );

        TransferResponse response = new TransferResponse(
                transferId,
                request.senderAccountNumber(),
                request.receiverAccountNumber(),
                request.amount(),
                "COMPLETED"
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}