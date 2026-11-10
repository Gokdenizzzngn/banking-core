package com.academy.banking.repository;

import com.academy.banking.config.DatabaseConnection;
import com.academy.banking.model.BankAccount;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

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

}