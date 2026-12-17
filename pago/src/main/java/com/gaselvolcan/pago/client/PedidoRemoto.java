package com.gaselvolcan.pago.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PedidoRemoto(
        Long id,
        String correoCliente,
        String estado,
        Long total,
        Boolean pagado) {
}
