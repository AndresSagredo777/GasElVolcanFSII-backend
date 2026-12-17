package com.gaselvolcan.usuarios.dto;

public record UsuarioResponse(
        Long id,
        String correo,
        String nombre,
        String telefono,
        String direccion,
        String rol) {
}
