package com.gaselvolcan.auth.dto;

public record LoginResponse(
        String token,
        String correo,
        String nombre,
        String telefono,
        String direccion,
        String rol) {
}