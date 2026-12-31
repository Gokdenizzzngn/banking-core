package com.academy.banking.repository;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

public class TestDatabase {

   public static JdbcClient jdbcClient() {
        return JdbcClient.create(new DriverManagerDataSource(
                System.getenv("DB_URL"),
                System.getenv("DB_USER"),
                System.getenv("DB_PASSWORD")
        ));
    }
}