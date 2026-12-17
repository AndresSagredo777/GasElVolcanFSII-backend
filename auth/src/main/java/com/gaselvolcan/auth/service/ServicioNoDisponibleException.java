package com.gaselvolcan.auth.service;

public class ServicioNoDisponibleException extends RuntimeException {
    public ServicioNoDisponibleException() {
        super("El servicio de usuarios no está disponible");
    }
}
