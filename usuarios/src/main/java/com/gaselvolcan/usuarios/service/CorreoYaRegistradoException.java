package com.gaselvolcan.usuarios.service;

public class CorreoYaRegistradoException extends RuntimeException {
    public CorreoYaRegistradoException() {
        super("Ya existe una cuenta con ese correo");
    }
}
