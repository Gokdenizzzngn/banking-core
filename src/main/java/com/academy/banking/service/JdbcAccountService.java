package com.academy.banking.service;

import com.academy.banking.exception.AccountAlreadyExistsException;
import com.academy.banking.model.BankAccount;
import com.academy.banking.repository.AccountRepository;

import java.util.Objects;
import java.sql.SQLException;

public class JdbcAccountService {

    private final AccountRepository accountRepository;

    public JdbcAccountService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    public void createAccount(BankAccount account)
            throws SQLException {

        Objects.requireNonNull(
                account,
                "Kaydedilecek hesap null olamaz."
        );

        try {
            accountRepository.save(account);

        } catch (SQLException e) {

            if ("23505".equals(e.getSQLState())) {
                throw new AccountAlreadyExistsException(
                        account.getAccountNumber()
                );
            }

            throw e;
        }
    }
}