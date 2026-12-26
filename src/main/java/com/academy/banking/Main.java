package com.academy.banking;

import com.academy.banking.service.BankService;
import com.academy.banking.transaction.TransactionType;
import com.academy.banking.transaction.Transaction;
import java.math.BigDecimal;
import com.academy.banking.exception.AccountAlreadyExistsException;
import com.academy.banking.service.JdbcAccountService;
import com.academy.banking.model.BankAccount;
import com.academy.banking.config.DatabaseConnection;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;
import java.util.List;
import com.academy.banking.repository.AccountRepository;
import java.util.Optional;
import com.academy.banking.exception.InsufficientFundsException;
import com.academy.banking.exception.AccountNotFoundException;


public class Main {

    public static void main(String[] args) throws SQLException {

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            System.out.println("PostgreSQL bağlantısı başarılı!");

            System.out.println(
                    "Bağlanılan veritabanı: "
                            + connection.getCatalog()
            );

        } catch (SQLException e) {

            System.out.println("Veritabanı bağlantısı başarısız!");
            e.printStackTrace();
        }
        AccountRepository repository = new AccountRepository();
        JdbcAccountService service = new JdbcAccountService(repository);

        try {
            UUID transferId = service.transfer(
                    "TR004",
                    "TR006",
                    new BigDecimal("100.00")
            );

            System.out.println("Transfer başarılı.");
            System.out.println("Transfer ID: " + transferId);

        } catch (AccountNotFoundException e) {
            System.out.println(e.getMessage());

        } catch (InsufficientFundsException e) {
            System.out.println(e.getMessage());

        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());

        } catch (SQLException e) {
            e.printStackTrace();
        }

//        AccountRepository repository = new AccountRepository();
//        JdbcAccountService service = new JdbcAccountService(repository);
//
//        try {
//            service.withdraw("TR004", new BigDecimal("2000.00"));
//
//
//
//            BankAccount account = service
//                    .getAccount("TR004")
//                    .orElseThrow();
//
//            System.out.println("Para çekme başarılı.");
//
//            System.out.println(
//                    "Yeni bakiye: " + account.getBalance()
//            );
//
//        } catch (InsufficientFundsException e) {
//            System.out.println(e.getMessage());
//
//        } catch (AccountNotFoundException e) {
//            System.out.println(e.getMessage());
//
//        } catch (SQLException e) {
//            e.printStackTrace();
//        }




//        AccountRepository repository =
//                new AccountRepository();
//        JdbcAccountService service = new JdbcAccountService(repository);
//        try {
//            BankAccount account = new BankAccount(
//                    "TR004",
//                    "Zeynep",
//                    new BigDecimal("1000.00")
//            );
//
//            service.createAccount(account);
//
//            System.out.println("Hesap başarıyla kaydedildi.");
//
//            System.out.println(
//                    repository.findByAccountNumber("TR004")
//                            .map(BankAccount::getOwnerName)
//                            .orElse("Hesap bulunamadı.")
//            );
//
//        } catch (AccountAlreadyExistsException ex) {
//            System.out.println(ex.getMessage());
//        } catch (SQLException exc) {
//            exc.printStackTrace();}
//
//            try {
//
//                List<BankAccount> accounts =
//                        repository.findAll();
//
//                for (BankAccount account : accounts) {
//
//                    System.out.println(
//                            account.getAccountNumber()
//                                    + " | "
//                                    + account.getOwnerName()
//                                    + " | "
//                                    + account.getBalance()
//                    );
//                }
//
//            } catch (SQLException e) {
//
//                System.err.println(
//                        "Hesaplar okunurken veritabanı hatası oluştu."
//                );
//
//                e.printStackTrace();
//            }
//        try {
//            Optional<BankAccount> account =
//                    repository.findByAccountNumber("TR05");
//
//            if (account.isPresent()) {
//                System.out.println(
//                        "Hesap bulundu: "
//                                + account.get().getOwnerName()
//                );
//            } else {
//                System.out.println("Hesap bulunamadı.");
//            }
//
//        } catch (SQLException e) {
//            e.printStackTrace();
//        }


//        BankService bankService = new BankService();
//
//        bankService.createAccount("TR001", "Ali");
//        bankService.createAccount("TR002", "Ayşe");
//
//        bankService.deposit(
//                "TR001",
//                new BigDecimal("1000.00")
//        );
//
//        bankService.deposit(
//                "TR002",
//                new BigDecimal("2000.00")
//        );
//
//        System.out.println("TRANSFER ÖNCESİ");
//
//        System.out.println(
//                "Ali bakiye: " +
//                        bankService.findAccount("TR001").getBalance()
//        );
//
//        System.out.println(
//                "Ayşe bakiye: " +
//                        bankService.findAccount("TR002").getBalance()
//        );
//
//       try {  bankService.transfer(
//               "TR001",
//               "TR002",
//               new BigDecimal("300.00"));
//
//       } catch (IllegalArgumentException e) {
//           System.out.println("Transfer hatası: " + e.getMessage());
//       }
//
//        System.out.println("TRANSFER SONRASI");
//
//        System.out.println(
//                "Ali: " +
//                        bankService.findAccount("TR001").getBalance()
//        );
//
//        System.out.println(
//                "Ayşe: " +
//                        bankService.findAccount("TR002").getBalance()
//        );
//
//
//        BankAccount ali = bankService.findAccount("TR001");
//
//        System.out.println("Ali'nin hesap hareketleri:");
//
//        for (Transaction transaction : ali.getTransactions()) {
//
//            System.out.println(
//                    "Tür: " + transaction.getType()
//                            + " | Tutar: " + transaction.getAmount()
//                            + " | Tarih: " + transaction.getCreatedAt()
//            );
//        }
    }
}


