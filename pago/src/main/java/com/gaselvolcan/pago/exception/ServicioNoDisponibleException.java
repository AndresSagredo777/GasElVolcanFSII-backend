package com.gaselvolcan.pago.exception;

public class ServicioNoDisponibleException extends RuntimeException {
    public ServicioNoDisponibleException() {
        super("El servicio de catálogo no está disponible");
    }
}
