package com.gaselvolcan.catalogo.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ActualizarPagoPedidoRequest(
        @NotNull Boolean pagado,
        @Size(max = 64) String referenciaPago) {
}
