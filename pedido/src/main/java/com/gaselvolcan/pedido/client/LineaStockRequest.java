package com.gaselvolcan.pedido.client;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record LineaStockRequest(
        @NotNull @Positive Long productoId,
        @NotNull @Positive @Max(100) Integer cantidad) {
}
