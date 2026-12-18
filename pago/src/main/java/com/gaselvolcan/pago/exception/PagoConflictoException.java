package com.gaselvolcan.pago.exception;

public class PagoConflictoException extends RuntimeException {
    public PagoConflictoException(String mensaje) {
        super(mensaje);
    }
}
