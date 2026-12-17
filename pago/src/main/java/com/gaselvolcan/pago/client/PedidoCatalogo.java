package com.gaselvolcan.pago.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PedidoCatalogo(
        Long id,
        String correoCliente,
        String estado,
        Long total,
        Boolean pagado) {
}
