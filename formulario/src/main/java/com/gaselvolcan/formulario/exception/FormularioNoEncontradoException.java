package com.gaselvolcan.formulario.exception;

public class FormularioNoEncontradoException extends RuntimeException {
    public FormularioNoEncontradoException(Long id) {
        super("Mensaje de contacto no encontrado: " + id);
    }
}