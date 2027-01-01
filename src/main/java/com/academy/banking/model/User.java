package com.academy.banking.model;

import java.util.UUID;

public record User(UUID id, String email, String passwordHash, String role)
{

}