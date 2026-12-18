package com.gaselvolcan.catalogo.dto;

import jakarta.validation.constraints.NotNull;

public record AjustarStockRequest(
        @NotNull(message = "La variación de stock es obligatoria") Integer delta) {
}
