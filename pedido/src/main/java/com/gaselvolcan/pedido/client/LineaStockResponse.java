package com.gaselvolcan.pedido.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record LineaStockResponse(
        Long productoId,
        String codigo,
        String nombre,
        Integer precioUnitario,
        Integer cantidad,
        Long subtotal) {
}
