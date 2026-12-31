package com.academy.banking.repository;

import com.academy.banking.config.DatabaseConnection;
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

    public void save(BankAccount account) throws SQLException {

        String sql = """
            INSERT INTO bank_accounts (
                account_number,
                owner_name,
                balance
            )
            VALUES (?, ?, ?)
            """;

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(
                    1,
                    account.getAccountNumber()
            );

            statement.setString(
                    2,
                    account.getOwnerName()
            );

            statement.setBigDecimal(
                    3,
                    account.getBalance()
            );

            int affectedRows = statement.executeUpdate();

            if (affectedRows != 1) {
                throw new SQLException(
                        "Hesap kaydedilemedi. Etkilenen satır: "
                                + affectedRows
                );
            }
        }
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

        if (sender.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException(senderNumber);
        }

        UUID transferId = UUID.randomUUID();

        changeBalance(senderNumber,amount.negate());

        changeBalance(receiverNumber,amount);

        insertTransferRecord(senderNumber,"TRANSFER_OUT", amount,transferId);

        insertTransferRecord(receiverNumber,"TRANSFER_IN", amount,transferId);


        return transferId;
    }

    private boolean insertTransferRequest(
            Connection connection,
            UUID idempotencyKey,
            String senderNumber,
            String receiverNumber,
            BigDecimal amount
    ) throws SQLException {

        String sql = """
            INSERT INTO transfer_requests (
                idempotency_key,
                sender_account_number,
                receiver_account_number,
                amount,
                status
            )
            VALUES (?, ?, ?, ?, 'PENDING')
            ON CONFLICT (idempotency_key) DO NOTHING
            """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setObject(1, idempotencyKey);
            statement.setString(2, senderNumber);
            statement.setString(3, receiverNumber);
            statement.setBigDecimal(4, amount);

            int affectedRows = statement.executeUpdate();

            return affectedRows == 1;
        }
    }
}
