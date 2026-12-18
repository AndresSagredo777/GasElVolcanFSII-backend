package com.gaselvolcan.usuarios.service;

public class UsuarioConflictoException extends RuntimeException {
    public UsuarioConflictoException(String mensaje) {
        super(mensaje);
    }
}
