package com.academy.banking.repository;

import com.academy.banking.config.DatabaseConnection;
import com.academy.banking.model.BankAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AccountRepositoryIntegrationTest {

    private AccountRepository repository;

    @BeforeEach
    void setUp() throws SQLException {

        String url = System.getenv("DB_URL");

        if (url == null || !url.endsWith("/banking_test_db")) {
            throw new IllegalStateException(
                    "Test yalnızca banking_test_db üzerinde çalışabilir."
            );
        }

        repository = new AccountRepository(TestDatabase.jdbcClient());

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            try (PreparedStatement statement =
                         connection.prepareStatement(
                                 "DELETE FROM transfer_requests"
                         )) {
                statement.executeUpdate();
            }

            try (PreparedStatement statement =
                         connection.prepareStatement(
                                 "DELETE FROM transactions"
                         )) {
                statement.executeUpdate();
            }

            try (PreparedStatement deleteStatement =
                         connection.prepareStatement(
                                 "DELETE FROM bank_accounts"
                         )) {
                deleteStatement.executeUpdate();
            }

            try (PreparedStatement insertStatement =
                         connection.prepareStatement("""
                                 INSERT INTO bank_accounts
                                 (account_number, owner_name, balance)
                                 VALUES (?, ?, ?)
                                 """)) {

                insertStatement.setString(1, "TEST001");
                insertStatement.setString(2, "Test User");
                insertStatement.setBigDecimal(
                        3,
                        new BigDecimal("1500.00")
                );

                insertStatement.executeUpdate();
            }
        }
    }

    @Test
    void shouldFindAccountByAccountNumber() throws SQLException {

        Optional<BankAccount> result =
                repository.findByAccountNumber("TEST001");

        assertTrue(result.isPresent());

        BankAccount account = result.orElseThrow();

        assertEquals("TEST001", account.getAccountNumber());
        assertEquals("Test User", account.getOwnerName());
        assertEquals(
                0,
                new BigDecimal("1500.00")
                        .compareTo(account.getBalance())
        );
    }

    @Test
    void shouldReturnEmptyWhenAccountDoesNotExist()
            throws SQLException {

        Optional<BankAccount> result =
                repository.findByAccountNumber("UNKNOWN");

        assertTrue(result.isEmpty());
    }
    @Test
    void shouldReturnAllAccounts() throws SQLException {

        String sql = """
            INSERT INTO bank_accounts
            (account_number, owner_name, balance)
            VALUES (?, ?, ?)
            """;

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement insertStatement =
                     connection.prepareStatement(sql)) {

            insertStatement.setString(1, "TEST002");
            insertStatement.setString(2, "Ayşe Test");
            insertStatement.setBigDecimal(
                    3,
                    new BigDecimal("2500.00")
            );

            insertStatement.executeUpdate();
        }

            // ACT
        List<BankAccount> accounts = repository.findAll();

        // ASSERT
        assertEquals(2, accounts.size());

        assertEquals("TEST001", accounts.get(0).getAccountNumber());

        assertEquals("TEST002", accounts.get(1).getAccountNumber());

        assertEquals(0, new BigDecimal("2500.00")
                .compareTo(accounts.get(1).getBalance()));
    }
}