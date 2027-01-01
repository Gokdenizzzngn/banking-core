package com.academy.banking.repository;

import com.academy.banking.TestcontainersConfiguration;
import com.academy.banking.model.BankAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class AccountRepositoryIntegrationTest {

    @Autowired
    private AccountRepository repository;

    @Autowired
    private JdbcClient jdbcClient;

    @BeforeEach
    void setUp() {

        jdbcClient.sql("DELETE FROM transfer_requests").update();
        jdbcClient.sql("DELETE FROM transactions").update();
        jdbcClient.sql("DELETE FROM bank_accounts").update();

        repository.save(new BankAccount(
                "TEST001", "Test User", new BigDecimal("1500.00")
        ));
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

     repository.save(new BankAccount("TEST002","Ayşe Test",new BigDecimal("2500.00")));

            // ACT
        List<BankAccount> accounts = repository.findAll();

        // ASSERT
        assertEquals(2, accounts.size());

        assertEquals("TEST001", accounts.get(0).getAccountNumber());

        assertEquals("TEST002", accounts.get(1).getAccountNumber());

        assertEquals(new BigDecimal("2500.00"), accounts.get(1).getBalance());
    }
}