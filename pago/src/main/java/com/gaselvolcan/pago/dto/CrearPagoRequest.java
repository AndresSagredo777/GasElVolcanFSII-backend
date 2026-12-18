package com.gaselvolcan.pago.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CrearPagoRequest(
        @NotNull @Positive Long pedidoId,
        @NotBlank @Size(max = 30) String metodoPago) {
}
