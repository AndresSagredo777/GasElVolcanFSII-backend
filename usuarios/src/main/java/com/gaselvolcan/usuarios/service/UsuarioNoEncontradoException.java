package com.gaselvolcan.usuarios.service;

public class UsuarioNoEncontradoException extends RuntimeException {
    public UsuarioNoEncontradoException(Long id) {
        super("Usuario no encontrado: " + id);
    }

    public UsuarioNoEncontradoException(String correo) {
        super("Usuario no encontrado: " + correo);
    }
}
