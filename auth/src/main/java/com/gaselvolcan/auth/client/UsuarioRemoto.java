package com.gaselvolcan.auth.client;

public record UsuarioRemoto(
        Long id,
        String correo,
        String nombre,
        String telefono,
        String direccion,
        String rol) {
}
