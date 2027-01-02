package com.academy.banking.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(

        @NotBlank(message = "E-posta boş olamaz.")
        @Email(message = "Geçerli bir e-posta girin.")
        @Size(max = 255, message = "E-posta en fazla 255 karakter olabilir.")
        String email,

        @NotBlank(message = "Şifre boş olamaz.")
        @Size(min = 8, max = 72, message = "Şifre 8 ile 72 karakter arasında olmalıdır.")
        String password
) {
}