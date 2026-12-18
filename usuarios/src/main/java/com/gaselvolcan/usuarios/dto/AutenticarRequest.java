package com.gaselvolcan.usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AutenticarRequest(
        @NotBlank @Email @Size(max = 255) String correo,
        @NotBlank @Size(max = 72) String password) {
}
