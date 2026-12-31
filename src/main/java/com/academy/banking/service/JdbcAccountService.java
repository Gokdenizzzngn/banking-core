package com.academy.banking.service;

import com.academy.banking.exception.AccountAlreadyExistsException;
import com.academy.banking.model.BankAccount;
import com.academy.banking.repository.AccountRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import java.util.Objects;
import java.util.UUID;
import java.sql.SQLException;
import java.util.Optional;
import java.math.BigDecimal;
import com.academy.banking.exception.AccountNotFoundException;
import com.academy.banking.exception.InsufficientFundsException;
import org.springframework.transaction.annotation.Transactional;


@Service
public class JdbcAccountService {

    private final AccountRepository accountRepository;

    public JdbcAccountService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    public void createAccount(BankAccount account) {

        Objects.requireNonNull(
                account,
                "Kaydedilecek hesap null olamaz."
        );

        try {
            accountRepository.save(account);

        } catch (DuplicateKeyException e)
            {
                throw new AccountAlreadyExistsException(
                        account.getAccountNumber()
                );
            }
        }
    public Optional<BankAccount> getAccount(
            String accountNumber
    ) throws SQLException {

        return accountRepository.findByAccountNumber(accountNumber);
    }

    @Transactional
    public void deposit(String accountNumber, BigDecimal amount)
            throws SQLException {

        if (accountNumber == null || accountNumber.isBlank()) {
            throw new IllegalArgumentException(
                    "Hesap numarası boş olamaz."
            );
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Yatırılan tutar sıfırdan büyük olmalıdır."
            );
        }

        boolean successful =
                accountRepository.deposit(accountNumber, amount);

        if (!successful) {
            throw new AccountNotFoundException(accountNumber);
        }
    }

    @Transactional
    public void withdraw(String accountNumber, BigDecimal amount)
            throws SQLException {

        if (accountNumber == null || accountNumber.isBlank()) {
            throw new IllegalArgumentException(
                    "Hesap numarası boş olamaz."
            );
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Çekilecek tutar sıfırdan büyük olmalıdır."
            );
        }

        boolean successful =
                accountRepository.withdraw(accountNumber, amount);

        if (!successful) {
            if (accountRepository
                    .findByAccountNumber(accountNumber)
                    .isEmpty()) {

                throw new AccountNotFoundException(accountNumber);
            }

            throw new InsufficientFundsException(accountNumber);
        }
    }

    @Transactional
    public UUID transfer(
            UUID idempotencyKey,
            String senderNumber,
            String receiverNumber,
            BigDecimal amount
    ) throws SQLException {

        if (senderNumber == null || senderNumber.isBlank()) {
            throw new IllegalArgumentException(
                    "Gönderen hesap numarası boş olamaz."
            );
        }

        if (receiverNumber == null || receiverNumber.isBlank()) {
            throw new IllegalArgumentException(
                    "Alıcı hesap numarası boş olamaz."
            );
        }

        if (senderNumber.equals(receiverNumber)) {
            throw new IllegalArgumentException(
                    "Aynı hesaba transfer yapılamaz."
            );
        }

        if (amount == null
                || amount.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "Transfer tutarı sıfırdan büyük olmalıdır."
            );
        }

        if (amount.scale() > 2) {
            throw new IllegalArgumentException(
                    "Transfer tutarı en fazla iki ondalık basamak içerebilir."
            );
        }

        return accountRepository.transfer(
                idempotencyKey,
                senderNumber,
                receiverNumber,
                amount
        );
    }


}