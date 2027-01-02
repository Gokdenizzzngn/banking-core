package com.academy.banking.service;

import com.academy.banking.TestcontainersConfiguration;
import com.academy.banking.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class TokenServiceIntegrationTest {

    @Autowired
    private TokenService tokenService;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Test
    void shouldCreateTokenForUser() {

        User user = new User(UUID.randomUUID(), "ali@test.com", "hash", "CUSTOMER");

        String token = tokenService.createToken(user);
        Jwt jwt = jwtDecoder.decode(token);

        assertEquals(user.id().toString(), jwt.getSubject());
        assertEquals("CUSTOMER", jwt.getClaimAsString("role"));
    }
}