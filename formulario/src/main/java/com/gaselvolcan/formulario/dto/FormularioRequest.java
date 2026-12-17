package com.gaselvolcan.formulario.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FormularioRequest(
        @NotBlank(message = "El nombre es obligatorio") @Size(max = 150) String nombre,
        @NotBlank(message = "El correo es obligatorio") @Email(message = "Formato de correo inválido") @Size(max = 255) String email,
        @Size(max = 150) String asunto,
        @NotBlank(message = "El mensaje es obligatorio") @Size(max = 2000) String mensaje) {
}