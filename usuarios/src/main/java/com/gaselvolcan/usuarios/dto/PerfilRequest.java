package com.gaselvolcan.usuarios.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PerfilRequest(
        @NotBlank @Size(max = 150) String nombre,
        @Size(max = 30) String telefono,
        @Size(max = 255) String direccion) {
}
