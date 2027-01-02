package com.academy.banking.service;

import com.academy.banking.exception.EmailAlreadyExistsException;
import com.academy.banking.exception.InvalidCredentialsException;
import com.academy.banking.model.User;
import com.academy.banking.repository.UserRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public User register(String email, String password) {

        String passwordHash = passwordEncoder.encode(password);

        User user = new User(
                UUID.randomUUID(),
                email.toLowerCase(Locale.ROOT),
                passwordHash,
                "CUSTOMER"
        );

        try {
            userRepository.save(user);

        } catch (DuplicateKeyException e) {
            throw new EmailAlreadyExistsException();
        }

        return user;
    }

    public User login(String email, String password) {

        User user = userRepository.findByEmail(email.toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new InvalidCredentialsException());

        if (!passwordEncoder.matches(password, user.passwordHash())) {
            throw new InvalidCredentialsException();
        }

        return user;
    }

}