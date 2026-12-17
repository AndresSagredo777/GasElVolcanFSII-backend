package com.gaselvolcan.pago.model;

import java.util.Locale;

public enum MetodoPago {
    EFECTIVO,
    DEBITO,
    CREDITO,
    TRANSFERENCIA;

    public static MetodoPago desde(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El método de pago es obligatorio");
        }
        try {
            return MetodoPago.valueOf(valor.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException error) {
            throw new IllegalArgumentException("Método de pago no válido: " + valor);
        }
    }
}
