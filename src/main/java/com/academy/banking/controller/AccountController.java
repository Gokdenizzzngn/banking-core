package com.academy.banking.controller;

import com.academy.banking.dto.AccountResponse;
import com.academy.banking.dto.CreateAccountRequest;
import com.academy.banking.exception.AccountNotFoundException;
import com.academy.banking.model.BankAccount;
import com.academy.banking.service.JdbcAccountService;
import java.net.URI;
import com.academy.banking.dto.DepositRequest;
import com.academy.banking.dto.WithdrawRequest;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.sql.SQLException;

@RestController
@RequestMapping("/api/v1/accounts")
public class AccountController {

    private final JdbcAccountService accountService;

    public AccountController(JdbcAccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/{accountNumber}")
    public AccountResponse getAccount(
            @PathVariable String accountNumber) throws SQLException {

        BankAccount account = accountService
                .getAccount(accountNumber)
                .orElseThrow(() ->
                        new AccountNotFoundException(accountNumber)
                );

        return toResponse(account);
    }

    @PostMapping
    public ResponseEntity<AccountResponse> createAccount(
            @Valid @RequestBody CreateAccountRequest request)
            throws SQLException {

        BankAccount account = new BankAccount(
                request.accountNumber(),
                request.ownerName(),
                request.initialBalance()
        );

        accountService.createAccount(account);

        URI location = URI.create(
                "/api/v1/accounts/" + account.getAccountNumber()
        );

        return ResponseEntity
                .created(location)
                .body(toResponse(account));
    }

    @PostMapping("/{accountNumber}/deposits")
    public AccountResponse deposit(
            @PathVariable String accountNumber,
            @Valid @RequestBody DepositRequest request
    ) throws SQLException {

        accountService.deposit(
                accountNumber,
                request.amount()
        );

        BankAccount updatedAccount = accountService
                .getAccount(accountNumber)
                .orElseThrow(() ->
                        new AccountNotFoundException(accountNumber)
                );

        return toResponse(updatedAccount);
    }

    private AccountResponse toResponse(BankAccount account) {
        return new AccountResponse(
                account.getAccountNumber(),
                account.getOwnerName(),
                account.getBalance()
        );
    }

    @PostMapping("/{accountNumber}/withdrawals")
    public AccountResponse withdraw(
            @PathVariable String accountNumber,
            @Valid @RequestBody WithdrawRequest request
    ) throws SQLException {

        accountService.withdraw(
                accountNumber,
                request.amount()
        );

        BankAccount updatedAccount = accountService
                .getAccount(accountNumber)
                .orElseThrow(() ->
                        new AccountNotFoundException(accountNumber)
                );

        return toResponse(updatedAccount);
    }

}