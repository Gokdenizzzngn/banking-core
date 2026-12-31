package com.academy.banking.service;

import com.academy.banking.exception.AccountAlreadyExistsException;
import com.academy.banking.exception.AccountNotFoundException;
import com.academy.banking.exception.IdempotencyConflictException;
import com.academy.banking.exception.InsufficientFundsException;
import com.academy.banking.model.BankAccount;
import com.academy.banking.repository.AccountRepository;
import com.academy.banking.repository.TestDatabase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JdbcAccountServiceIntegrationTest {

    private JdbcAccountService service;
    private String accountNumber;

    @BeforeEach
    void setUp() throws SQLException {

        String url = System.getenv("DB_URL");

        if (url == null || !url.endsWith("/banking_test_db")) {
            throw new IllegalStateException(
                    "Test yalnızca banking_test_db üzerinde çalışabilir."
            );
        }

        service = new JdbcAccountService(
                new AccountRepository(TestDatabase.jdbcClient())
        );

        // Her test, 100 TL'lik yeni bir hesapla başlar
        accountNumber = "T" + UUID.randomUUID().toString().substring(0, 8);

        service.createAccount(new BankAccount(
                accountNumber, "Test User", new BigDecimal("100.00")
        ));
    }

    private void assertBalance(String expected) throws SQLException {

        BigDecimal balance = service.getAccount(accountNumber)
                .orElseThrow()
                .getBalance();

        assertEquals(new BigDecimal(expected), balance);
    }

    @Test
    void shouldDecreaseBalanceWhenWithdrawing() throws SQLException {

        service.withdraw(accountNumber, new BigDecimal("30.00"));

        assertBalance("70.00");
    }

    @Test
    void shouldRejectWithdrawalWhenBalanceIsInsufficient() throws SQLException {

        // 1. 500 TL çekmeye çalışınca InsufficientFundsException fırlattığını doğrula

        assertThrows(
                InsufficientFundsException.class,
                () ->  service.withdraw(accountNumber, new BigDecimal("500.00")));

        // 2. Bakiyenin hâlâ 100.00 olduğunu doğrula

        assertBalance("100.00");

    }

    @Test
    void shouldRejectWithdrawalWhenAccountDoesNotExist() {

        // "YOK" hesabından para çekmeye çalışınca
        // AccountNotFoundException fırlattığını doğrula

        assertThrows(
                AccountNotFoundException.class,
                () ->  service.withdraw("YOK", new BigDecimal("100.00")));

    }

    @Test
    void shouldIncreaseBalanceWhenDepositing() throws SQLException {

        // 1. 50 TL yatır

        service.deposit(accountNumber,new BigDecimal("50.00"));

        // 2. Bakiyenin 150.00 olduğunu doğrula

        assertBalance("150.00");

    }

    @Test
    void shouldRejectDepositWhenAccountDoesNotExist() {

        // Olmayan hesaba para yaıtırınca AccountNotFoundException hatası fırlat.

        assertThrows(
                AccountNotFoundException.class,
                () ->  service.deposit("YOK", new BigDecimal("500.00")));

    }

    @Test
    void shouldRejectTransferWhenBalanceIsInsufficient() throws SQLException {

        String receiverNumber = "R" + UUID.randomUUID().toString().substring(0, 8);

        service.createAccount(new BankAccount(
                receiverNumber, "Receiver", new BigDecimal("0.00")
        ));

        assertThrows(
                InsufficientFundsException.class,
                () -> service.transfer(UUID.randomUUID(),
                        accountNumber, receiverNumber, new BigDecimal("500.00")));

        assertBalance("100.00");
    }

    @Test
    void shouldRejectTransferWhenReceiverDoesNotExist() throws SQLException {

        // Alıcı yoksa hata fırlattığını ve gönderenden bakiyeyi değişmediğini kontrol et.

        assertThrows(
                AccountNotFoundException.class,
                () -> service.transfer(UUID.randomUUID(),
                        accountNumber, "YOK", new BigDecimal("50.00")));

        assertBalance("100.00");
    }

    @Test
    void shouldRejectTransferToSameAccount() throws SQLException {

        // Kendine para göndermeye çalışınca hata fırlattığını ve bakiyeyi değişmediğini kontrol et.

        assertThrows(
                IllegalArgumentException.class,
                () -> service.transfer(UUID.randomUUID(),
                        accountNumber, accountNumber, new BigDecimal("50.00")));

        assertBalance("100.00");
    }

    @Test
    void shouldRejectAccountWhenNumberAlreadyExists() throws SQLException {

        assertThrows(
                AccountAlreadyExistsException.class,
                () -> service.createAccount(new BankAccount(
                        accountNumber, "Test User")));
    }

    @Test
    void shouldTransferOnlyOnceWhenSameRequestIsRepeated() throws SQLException {

        String receiverNumber = "R" + UUID.randomUUID().toString().substring(0, 8);

        service.createAccount(new BankAccount(
                receiverNumber, "Receiver", new BigDecimal("0.00")
        ));

        UUID key = UUID.randomUUID();

        UUID firstId = service.transfer(key,accountNumber,receiverNumber, new BigDecimal("30.00"));

        UUID secondId = service.transfer(key,accountNumber,receiverNumber, new BigDecimal("30.00"));

         assertEquals(firstId,secondId);

        assertBalance("70.00");
    }

    @Test
    void shouldRejectReusedKeyWithDifferentAmount() throws SQLException
    {
        String receiverNumber = "R" + UUID.randomUUID().toString().substring(0, 8);

        service.createAccount(new BankAccount(
                receiverNumber, "Receiver", new BigDecimal("0.00")
        ));

        UUID key = UUID.randomUUID();

       service.transfer(key,accountNumber,receiverNumber, new BigDecimal("30.00"));

        assertThrows(
                IdempotencyConflictException.class,
                () -> service.transfer(key,accountNumber,receiverNumber,new BigDecimal("50.00")));

        assertBalance("70.00");
    }
}