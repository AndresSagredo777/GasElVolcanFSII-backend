package com.gaselvolcan.pedido.exception;

public class ServicioNoDisponibleException extends RuntimeException {
    public ServicioNoDisponibleException() {
        super("El servicio de catálogo no está disponible");
    }
}
