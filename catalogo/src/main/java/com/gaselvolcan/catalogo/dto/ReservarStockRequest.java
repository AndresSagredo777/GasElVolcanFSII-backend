package com.gaselvolcan.catalogo.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

public record ReservarStockRequest(
        @NotEmpty @Size(max = 50) List<@Valid LineaStockRequest> productos) {
}
