package com.academy.banking.controller;

import com.academy.banking.dto.RegisterRequest;
import com.academy.banking.dto.UserResponse;
import com.academy.banking.model.User;
import com.academy.banking.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {

        User user = userService.register(request.email(), request.password());

        return new UserResponse(user.id(), user.email());
    }
}