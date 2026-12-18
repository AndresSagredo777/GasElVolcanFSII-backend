package com.gaselvolcan.pedido.dto;

import com.gaselvolcan.pedido.model.EstadoPedido;
import jakarta.validation.constraints.NotNull;

public record ActualizarEstadoPedidoRequest(@NotNull EstadoPedido estado) {
}
