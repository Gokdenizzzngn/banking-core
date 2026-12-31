package com.academy.banking.repository;

import com.academy.banking.config.DatabaseConnection;
import com.academy.banking.model.BankAccount;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AccountTransferIntegrationTest {

    @Test
    void shouldTransferMoneyBetweenAccounts() throws SQLException {

        String url = System.getenv("DB_URL");

        if (url == null || !url.endsWith("/banking_test_db")) {
            throw new IllegalStateException(
                    "Test yalnızca banking_test_db üzerinde çalışabilir."
            );
        }

        // Her test çalışmasında farklı hesap numaraları oluştur.
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        String senderNumber = "S" + suffix;
        String receiverNumber = "R" + suffix;

        AccountRepository repository = new AccountRepository(TestDatabase.jdbcClient());

        try {
            // ARRANGE
            insertAccount(senderNumber, "Sender", "1000.00");
            insertAccount(receiverNumber, "Receiver", "500.00");

            // ACT
            UUID transferId = repository.transfer(UUID.randomUUID(),
                    senderNumber,
                    receiverNumber,
                    new BigDecimal("200.00")
            );

            // ASSERT
            assertNotNull(transferId);

            BankAccount sender = repository
                    .findByAccountNumber(senderNumber)
                    .orElseThrow();

            BankAccount receiver = repository
                    .findByAccountNumber(receiverNumber)
                    .orElseThrow();

            assertEquals(
                    0,
                    new BigDecimal("800.00")
                            .compareTo(sender.getBalance())
            );

            assertEquals(
                    0,
                    new BigDecimal("700.00")
                            .compareTo(receiver.getBalance())
            );

            // TODO: İki transfer hareketini de doğrulayacağız.
            String sql = """
        SELECT account_number, type, amount, transfer_id
        FROM transactions
        WHERE transfer_id = ?
        """;

            try (Connection connection = DatabaseConnection.getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setObject(1, transferId);

                int transferOutCount = 0;
                int transferInCount = 0;

                try (ResultSet resultSet = statement.executeQuery())
                {


                    while (resultSet.next()) {

                        String transactionType = resultSet.getString("type");

                        UUID databaseTransferId =
                                resultSet.getObject("transfer_id", UUID.class);

                        assertEquals(transferId, databaseTransferId);

                        if (transactionType.equals("TRANSFER_OUT")) {
                            transferOutCount++;
                        }

                        if (transactionType.equals("TRANSFER_IN")) {
                            transferInCount++;

                            assertEquals(transferId, databaseTransferId);
                        }
                    }
                }
                assertEquals(1, transferInCount);
                assertEquals(1, transferOutCount);

            }

        } finally {
            cleanup(senderNumber, receiverNumber);
        }
    }

    private void insertAccount(
            String accountNumber,
            String ownerName,
            String balance
    ) throws SQLException {

        String sql = """
                INSERT INTO bank_accounts
                    (account_number, owner_name, balance)
                VALUES (?, ?, ?)
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, accountNumber);
            statement.setString(2, ownerName);
            statement.setBigDecimal(
                    3,
                    new BigDecimal(balance)
            );

            statement.executeUpdate();
        }
    }

    private void cleanup(
            String senderNumber,
            String receiverNumber
    ) throws SQLException {

        try (Connection connection =
                     DatabaseConnection.getConnection()) {


            try (PreparedStatement statement =
                         connection.prepareStatement("""
                     DELETE FROM transfer_requests
                     WHERE sender_account_number = ?
                     """)) {

                statement.setString(1, senderNumber);
                statement.executeUpdate();
            }

            try (PreparedStatement statement =
                         connection.prepareStatement("""
                                 DELETE FROM transactions
                                 WHERE account_number IN (?, ?)
                                 """)) {

                statement.setString(1, senderNumber);
                statement.setString(2, receiverNumber);
                statement.executeUpdate();
            }

            try (PreparedStatement statement =
                         connection.prepareStatement("""
                                 DELETE FROM bank_accounts
                                 WHERE account_number IN (?, ?)
                                 """)) {

                statement.setString(1, senderNumber);
                statement.setString(2, receiverNumber);
                statement.executeUpdate();
            }
        }
    }
}