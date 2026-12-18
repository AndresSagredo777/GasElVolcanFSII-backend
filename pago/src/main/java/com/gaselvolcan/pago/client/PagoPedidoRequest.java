package com.gaselvolcan.pago.client;

public record PagoPedidoRequest(
        boolean pagado,
        String referenciaPago) {
}
