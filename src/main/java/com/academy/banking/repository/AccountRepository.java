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
import org.springframework.stereotype.Repository;

@Repository
public class AccountRepository {

    public List<BankAccount> findAll() throws SQLException {

        String sql = """
                SELECT account_number, owner_name, balance
                FROM bank_accounts
                ORDER BY account_number
                """;

        List<BankAccount> accounts = new ArrayList<>();

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql);

             ResultSet resultSet =
                     statement.executeQuery()) {

            while (resultSet.next()) {

                accounts.add(mapRow(resultSet));
            }
        }

        return accounts;
    }

    private BankAccount mapRow(ResultSet resultSet)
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

    public Optional<BankAccount> findByAccountNumber(String accountNumber) throws SQLException {

        String sql = """
            SELECT account_number, owner_name, balance
            FROM bank_accounts
            WHERE account_number = ?
            """;

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, accountNumber);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return Optional.of(mapRow(resultSet));
                }

                return Optional.empty();
            }
        }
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

    public boolean deposit(String accountNumber, BigDecimal amount)
            throws SQLException {

        String updateSql = """
            UPDATE bank_accounts
            SET balance = balance + ?
            WHERE account_number = ?
            """;

        String insertSql = """
            INSERT INTO transactions (
                account_number, type, amount
            )
            VALUES (?, 'DEPOSIT', ?)
            """;

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                int affectedRows;

                try (PreparedStatement statement =
                             connection.prepareStatement(updateSql)) {

                    statement.setBigDecimal(1, amount);
                    statement.setString(2, accountNumber);

                    affectedRows = statement.executeUpdate();
                }

                if (affectedRows == 0) {
                    connection.rollback();
                    return false;
                }

                if (affectedRows != 1) {
                    throw new SQLException(
                            "Beklenmeyen güncellenen hesap sayısı: "
                                    + affectedRows
                    );
                }

                try (PreparedStatement statement =
                             connection.prepareStatement(insertSql)) {

                    statement.setString(1, accountNumber);
                    statement.setBigDecimal(2, amount);

                    statement.executeUpdate();
                }

                connection.commit();
                return true;

            } catch (SQLException | RuntimeException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                throw e;
            }
        }
    }

    public boolean withdraw(String accountNumber, BigDecimal amount)
            throws SQLException {

        String updateSql = """
            UPDATE bank_accounts
            SET balance = balance - ?
            WHERE account_number = ?
              AND balance >= ?
            """;

        String insertSql = """
            INSERT INTO transactions (
                account_number, type, amount
            )
            VALUES (?, 'WITHDRAW', ?)
            """;

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                int affectedRows;

                try (PreparedStatement statement =
                             connection.prepareStatement(updateSql)) {

                    statement.setBigDecimal(1, amount);
                    statement.setString(2, accountNumber);
                    statement.setBigDecimal(3, amount);

                    affectedRows = statement.executeUpdate();
                }

                if (affectedRows == 0) {
                    connection.rollback();
                    return false;
                }

                if (affectedRows != 1) {
                    throw new SQLException(
                            "Beklenmeyen güncellenen satır sayısı: "
                                    + affectedRows
                    );
                }

                try (PreparedStatement statement =
                             connection.prepareStatement(insertSql)) {

                    statement.setString(1, accountNumber);
                    statement.setBigDecimal(2, amount);

                    int insertedRows = statement.executeUpdate();

                    if (insertedRows != 1) {
                        throw new SQLException(
                                "Para çekme hareketi kaydedilemedi."
                        );
                    }
                }

                connection.commit();
                return true;

            } catch (SQLException | RuntimeException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }

                throw e;
            }
        }
    }

    private UUID executeTransfer(
            Connection connection,
            String senderNumber,
            String receiverNumber,
            BigDecimal amount
    ) throws SQLException {

        String lockSql = """
            SELECT account_number, balance
            FROM bank_accounts
            WHERE account_number IN (?, ?)
            ORDER BY account_number
            FOR UPDATE
            """;

        String withdrawSql = """
            UPDATE bank_accounts
            SET balance = balance - ?
            WHERE account_number = ?
              AND balance >= ?
            """;

        String depositSql = """
            UPDATE bank_accounts
            SET balance = balance + ?
            WHERE account_number = ?
            """;

        String historySql = """
            INSERT INTO transactions
                (account_number, type, amount, transfer_id)
            VALUES (?, ?, ?, ?)
            """;

        BigDecimal senderBalance = null;
        boolean receiverExists = false;

        // 1. Hesapları kilitle ve bakiyeyi oku.
        try (PreparedStatement statement =
                     connection.prepareStatement(lockSql)) {

            statement.setString(1, senderNumber);
            statement.setString(2, receiverNumber);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {

                    String accountNumber =
                            resultSet.getString("account_number");

                    if (accountNumber.equals(senderNumber)) {
                        senderBalance =
                                resultSet.getBigDecimal("balance");
                    }

                    if (accountNumber.equals(receiverNumber)) {
                        receiverExists = true;
                    }
                }
            }
        }

        // 2. Hesapların varlığını ve bakiyeyi kontrol et.
        if (senderBalance == null) {
            throw new AccountNotFoundException(senderNumber);
        }

        if (!receiverExists) {
            throw new AccountNotFoundException(receiverNumber);
        }

        if (senderBalance.compareTo(amount) < 0) {
            throw new InsufficientFundsException(senderNumber);
        }

        // 3. Gönderenin bakiyesini azalt.
        try (PreparedStatement statement =
                     connection.prepareStatement(withdrawSql)) {

            statement.setBigDecimal(1, amount);
            statement.setString(2, senderNumber);
            statement.setBigDecimal(3, amount);

            if (statement.executeUpdate() != 1) {
                throw new SQLException(
                        "Gönderen bakiyesi güncellenemedi."
                );
            }
        }

        // 4. Alıcının bakiyesini artır.
        try (PreparedStatement statement =
                     connection.prepareStatement(depositSql)) {

            statement.setBigDecimal(1, amount);
            statement.setString(2, receiverNumber);

            if (statement.executeUpdate() != 1) {
                throw new SQLException(
                        "Alıcı bakiyesi güncellenemedi."
                );
            }
        }

        // 5. Tek bir transfer UUID'si oluştur.
        UUID transferId = UUID.randomUUID();

        // 6. İki hareket kaydını oluştur.
        try (PreparedStatement statement =
                     connection.prepareStatement(historySql)) {

            statement.setString(1, senderNumber);
            statement.setString(2, "TRANSFER_OUT");
            statement.setBigDecimal(3, amount);
            statement.setObject(4, transferId);

            int senderRows = statement.executeUpdate();

            if (senderRows != 1) {
                throw new SQLException(
                        "Gönderen transfer hareketi kaydedilemedi."
                );
            }

            statement.setString(1, receiverNumber);
            statement.setString(2, "TRANSFER_IN");
            statement.setBigDecimal(3, amount);
            statement.setObject(4, transferId);

            int receiverRows = statement.executeUpdate();

            if (receiverRows != 1) {
                throw new SQLException(
                        "Alıcı transfer hareketi kaydedilemedi."
                );
            }
        }

        return transferId;
    }

    public UUID transfer(
            String senderNumber,
            String receiverNumber,
            BigDecimal amount
    ) throws SQLException {

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                UUID transferId = executeTransfer(
                        connection,
                        senderNumber,
                        receiverNumber,
                        amount
                );

                connection.commit();

                return transferId;

            } catch (SQLException | RuntimeException e) {

                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }

                throw e;
            }
        }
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
