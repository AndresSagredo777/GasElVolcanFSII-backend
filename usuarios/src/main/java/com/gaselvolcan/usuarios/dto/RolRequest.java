package com.gaselvolcan.usuarios.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RolRequest(
        @NotBlank @Size(max = 20) String rol) {
}
