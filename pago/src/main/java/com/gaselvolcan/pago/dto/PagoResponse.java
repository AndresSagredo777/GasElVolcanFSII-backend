package com.gaselvolcan.pago.dto;

import java.time.LocalDateTime;

import com.gaselvolcan.pago.model.EstadoPago;
import com.gaselvolcan.pago.model.MetodoPago;

public record PagoResponse(
        Long id,
        Long pedidoId,
        String correoCliente,
        Long monto,
        MetodoPago metodoPago,
        EstadoPago estado,
        String referencia,
        Integer intentos,
        LocalDateTime creadoEn,
        LocalDateTime actualizadoEn) {
}
