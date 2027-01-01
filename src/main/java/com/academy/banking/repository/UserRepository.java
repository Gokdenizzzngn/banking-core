package com.academy.banking.repository;

import com.academy.banking.model.User;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class UserRepository {

    private final JdbcClient jdbcClient;

    public UserRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public void save(User user) {
        String sql = """
                        INSERT INTO users (id, email, password_hash, role)
                        VALUES (:id, :email, :passwordHash, :role)
                        """;
        jdbcClient.sql(sql)
                .param("id", user.id())
                .param("email", user.email())
                .param("passwordHash", user.passwordHash())
                .param("role", user.role())
                .update();
    }

    public Optional<User> findByEmail(String email) {
        return jdbcClient.sql("""
                        SELECT id, email, password_hash, role
                        FROM users
                        WHERE email = :email
                        """)
                .param("email", email)
                .query(User.class)
                .optional();
    }
}