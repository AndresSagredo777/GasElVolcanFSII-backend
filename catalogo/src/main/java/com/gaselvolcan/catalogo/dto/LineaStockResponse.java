package com.gaselvolcan.catalogo.dto;

public record LineaStockResponse(
        Long productoId,
        String codigo,
        String nombre,
        Integer precioUnitario,
        Integer cantidad,
        Long subtotal) {
}
