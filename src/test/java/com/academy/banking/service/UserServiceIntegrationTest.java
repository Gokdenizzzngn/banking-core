package com.academy.banking.service;

import com.academy.banking.TestcontainersConfiguration;
import com.academy.banking.exception.AccountNotFoundException;
import com.academy.banking.exception.EmailAlreadyExistsException;
import com.academy.banking.model.User;
import com.academy.banking.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class UserServiceIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void shouldStoreHashInsteadOfPassword() {

        String email = UUID.randomUUID() + "@test.com";

        userService.register(email, "secret123");

        User user = userRepository.findByEmail(email).orElseThrow();

        assertNotEquals("secret123", user.passwordHash());
        assertTrue(passwordEncoder.matches("secret123", user.passwordHash()));
        assertEquals("CUSTOMER", user.role());
    }

    @Test
    void shouldRejectDuplicateEmail() {

        String email = UUID.randomUUID() + "@test.com";
        userService.register(email, "secret123");

        assertThrows(
                EmailAlreadyExistsException.class,
                () -> userService.register(email.toUpperCase(), "another123"));
    }

}