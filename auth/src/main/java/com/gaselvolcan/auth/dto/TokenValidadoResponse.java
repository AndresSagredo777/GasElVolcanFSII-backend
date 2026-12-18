package com.gaselvolcan.auth.dto;

public record TokenValidadoResponse(
        Long id,
        String correo,
        String rol,
        long expiraEn) {
}
