package com.academy.banking.dto;

import java.util.UUID;

public record UserResponse(UUID id, String email) {
}