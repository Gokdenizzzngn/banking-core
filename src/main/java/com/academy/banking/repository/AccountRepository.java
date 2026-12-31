package com.academy.banking.repository;

import com.academy.banking.config.DatabaseConnection;
import com.academy.banking.exception.IdempotencyConflictException;
import com.academy.banking.model.BankAccount;
import java.util.UUID;
import com.academy.banking.exception.AccountNotFoundException;
import com.academy.banking.exception.InsufficientFundsException;


import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class AccountRepository {

    private final JdbcClient jdbcClient;

    public AccountRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public List<BankAccount> findAll() {

        String sql = """
            SELECT account_number, owner_name, balance
            FROM bank_accounts
            ORDER BY account_number
            """;

        return jdbcClient.sql(sql)
                .query(this::mapRow)
                .list();
    }

    private BankAccount mapRow(ResultSet resultSet, int rowNumber)
            throws SQLException {

        String accountNumber =
                resultSet.getString("account_number");

        String ownerName =
                resultSet.getString("owner_name");

        BigDecimal balance =
                resultSet.getBigDecimal("balance");

        return new BankAccount(
                accountNumber,
                ownerName,
                balance
        );
    }

    public Optional<BankAccount> findByAccountNumber(String accountNumber) {

        String sql = """
            SELECT account_number, owner_name, balance
            FROM bank_accounts
            WHERE account_number = :accountNumber
            """;

        return jdbcClient.sql(sql)
                .param("accountNumber", accountNumber)
                .query(this::mapRow)
                .optional();
    }

    public void save(BankAccount account) {

        String sql = """
            INSERT INTO bank_accounts (account_number, owner_name, balance)
            VALUES (:accountNumber,:ownerName,:balance)
            """;

        jdbcClient.sql(sql)
                .param("accountNumber", account.getAccountNumber())
                .param("ownerName", account.getOwnerName())
                .param("balance", account.getBalance())
                .update();
    }
    public boolean deposit(String accountNumber, BigDecimal amount) {

        String updateSql = """
            UPDATE bank_accounts
            SET balance = balance + :amount
            WHERE account_number = :accountNumber
            """;

        String insertSql = """
            INSERT INTO transactions (account_number, type, amount)
            VALUES (:accountNumber, 'DEPOSIT', :amount)
            """;

        int affectedRows = jdbcClient.sql(updateSql)
                .param("amount", amount)
                .param("accountNumber", accountNumber)
                .update();

        if (affectedRows == 0) {
            return false;
        }

        jdbcClient.sql(insertSql)
                .param("accountNumber", accountNumber)
                .param("amount", amount)
                .update();

        return true;
    }

    public boolean withdraw(String accountNumber, BigDecimal amount) {

        String updateSql = """
            UPDATE bank_accounts
            SET balance = balance - :amount
            WHERE account_number = :accountNumber AND balance >= :amount
            """;

        String insertSql = """
            INSERT INTO transactions (account_number, type, amount)
            VALUES (:accountNumber, 'WITHDRAW', :amount)
            """;

        int affectedRows = jdbcClient.sql(updateSql)
                .param("amount", amount)
                .param("accountNumber", accountNumber)
                .update();

        if (affectedRows == 0) {
            return false;
        }

        jdbcClient.sql(insertSql)
                .param("accountNumber", accountNumber)
                .param("amount", amount)
                .update();

        return true;
    }

    private void changeBalance(String accountNumber, BigDecimal change) {

        String sql = """
            UPDATE bank_accounts
            SET balance = balance + :change
            WHERE account_number = :accountNumber
            """;

        jdbcClient.sql(sql)
                .param("change", change)
                .param("accountNumber",accountNumber)
                .update();
    }

    private void insertTransferRecord(
            String accountNumber,
            String type,
            BigDecimal amount,
            UUID transferId
    ) {

        String insertSql = """
            INSERT INTO transactions (account_number, type, amount, transfer_id)
            VALUES (:accountNumber, :type, :amount, :transferId)
            """;

        jdbcClient.sql(insertSql)
                .param("accountNumber", accountNumber)
                .param("type",type)
                .param("amount",amount)
                .param("transferId",transferId)
                .update();
    }

    private BankAccount findInList(
            List<BankAccount> accounts,
            String accountNumber
    ) {
        for (BankAccount account : accounts) {
            if (account.getAccountNumber().equals(accountNumber)) {
                return account;
            }
        }

        throw new AccountNotFoundException(accountNumber);
    }

    public UUID transfer(
            UUID idempotencyKey,
            String senderNumber,
            String receiverNumber,
            BigDecimal amount
    ) {
        String lockSql = """
            SELECT account_number, owner_name, balance
            FROM bank_accounts
            WHERE account_number IN (:sender, :receiver)
            ORDER BY account_number
            FOR UPDATE
            """;

        List<BankAccount> accounts = jdbcClient.sql(lockSql)
                .param("sender", senderNumber)
                .param("receiver", receiverNumber)
                .query(this::mapRow)
                .list();

        BankAccount sender = findInList(accounts, senderNumber);
        findInList(accounts, receiverNumber); // alıcı yoksa hata fırlatır

        boolean isNewRequest = insertTransferRequest(
                idempotencyKey, senderNumber, receiverNumber, amount);

        if (!isNewRequest) {
            return findTransferId(idempotencyKey,senderNumber,receiverNumber,amount);   // para göndermeden ilk transferin kimliğini dön
        }

        if (sender.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException(senderNumber);
        }

        UUID transferId = UUID.randomUUID();

        changeBalance(senderNumber,amount.negate());

        changeBalance(receiverNumber,amount);

        insertTransferRecord(senderNumber,"TRANSFER_OUT", amount,transferId);

        insertTransferRecord(receiverNumber,"TRANSFER_IN", amount,transferId);

        completeTransferRequest(idempotencyKey, transferId);

        return transferId;
    }

    private boolean insertTransferRequest(
            UUID idempotencyKey,
            String senderNumber,
            String receiverNumber,
            BigDecimal amount
    ) {
        String sql = """
            INSERT INTO transfer_requests
                (idempotency_key, sender_account_number,
                 receiver_account_number, amount, status)
            VALUES (:idempotencyKey, :sender, :receiver, :amount, 'PENDING')
            ON CONFLICT (idempotency_key) DO NOTHING
            """;

        int affectedRows = jdbcClient.sql(sql)
                .param("idempotencyKey", idempotencyKey)
                .param("sender", senderNumber)
                .param("receiver", receiverNumber)
                .param("amount", amount)
                .update();

        return affectedRows == 1;
    }

    private UUID findTransferId(
            UUID idempotencyKey,
            String senderNumber,
            String receiverNumber,
            BigDecimal amount
    ) {
        String sql = """
            SELECT transfer_id
            FROM transfer_requests
            WHERE idempotency_key = :idempotencyKey
              AND sender_account_number = :senderNumber
              AND receiver_account_number = :receiverNumber
              AND amount = :amount
            """;

        return jdbcClient.sql(sql)
                .param("idempotencyKey", idempotencyKey)
                .param("senderNumber", senderNumber)
                .param("receiverNumber", receiverNumber)
                .param("amount", amount)
                .query(UUID.class)
                .optional()
                .orElseThrow(() -> new IdempotencyConflictException(idempotencyKey));
    }

    private void completeTransferRequest(UUID idempotencyKey, UUID transferId) {

        String sql = """
            UPDATE transfer_requests
            SET transfer_id = :transferId, status = 'COMPLETED'
            WHERE idempotency_key = :idempotencyKey
            """;

        jdbcClient.sql(sql)
                .param("idempotencyKey", idempotencyKey)
                .param("transferId", transferId)
                .update();
    }

}
