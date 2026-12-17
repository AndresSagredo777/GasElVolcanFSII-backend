package com.gaselvolcan.auth.service;

import java.util.Locale;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;

import com.gaselvolcan.auth.client.UsuarioRemoto;
import com.gaselvolcan.auth.client.UsuariosClient;
import com.gaselvolcan.auth.dto.LoginRequest;
import com.gaselvolcan.auth.dto.LoginResponse;
import com.gaselvolcan.auth.dto.RegistroRequest;
import com.gaselvolcan.auth.dto.TokenValidadoResponse;
import com.gaselvolcan.auth.security.JwtService;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;

@Service
public class AuthService {

    private final UsuariosClient usuarios;
    private final JwtService jwt;

    public AuthService(UsuariosClient usuarios, JwtService jwt) {
        this.usuarios = usuarios;
        this.jwt = jwt;
    }

    public LoginResponse login(LoginRequest request) {
        UsuarioRemoto usuario = usuarios.autenticar(
                new LoginRequest(normalizar(request.correo()), request.password()));
        return respuesta(usuario);
    }

    public LoginResponse registrar(RegistroRequest request) {
        UsuarioRemoto usuario = usuarios.registrar(new RegistroRequest(
                request.nombre().trim(),
                normalizar(request.correo()),
                limpiar(request.telefono()),
                limpiar(request.direccion()),
                request.password()));
        return respuesta(usuario);
    }

    public TokenValidadoResponse validar(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new BadCredentialsException("Token inválido");
        }
        try {
            Claims claims = jwt.validar(authorization.substring(7));
            Number uid = claims.get("uid", Number.class);
            return new TokenValidadoResponse(
                    uid == null ? null : uid.longValue(),
                    claims.getSubject(),
                    claims.get("rol", String.class),
                    claims.getExpiration().getTime());
        } catch (JwtException | IllegalArgumentException error) {
            throw new BadCredentialsException("Token inválido");
        }
    }

    private LoginResponse respuesta(UsuarioRemoto usuario) {
        return new LoginResponse(
                jwt.generar(usuario.id(), usuario.correo(), usuario.rol()),
                usuario.correo(),
                usuario.nombre(),
                usuario.telefono(),
                usuario.direccion(),
                usuario.rol());
    }

    private String normalizar(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    private String limpiar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
