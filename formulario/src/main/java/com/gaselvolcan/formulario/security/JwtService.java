package com.gaselvolcan.formulario.security;

import java.nio.charset.StandardCharsets;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;

@Service
public class JwtService {

    @Value("${app.jwt.secret}")
    private String secret;

    @Value("${app.jwt.issuer}")
    private String issuer;

    private JwtParser parser;

    @PostConstruct
    void inicializar() {
        SecretKey clave = crearClave();
        parser = Jwts.parser()
                .verifyWith(clave)
                .requireIssuer(issuer)
                .build();
    }

    public Claims validar(String token) {
        return parser.parseSignedClaims(token).getPayload();
    }

    private SecretKey crearClave() {
        byte[] bytes = null;
        try {
            bytes = Decoders.BASE64.decode(secret);
        } catch (RuntimeException error) {
            try {
                bytes = Decoders.BASE64URL.decode(secret);
            } catch (RuntimeException ignored) {
                bytes = null;
            }
        }
        if (bytes == null || bytes.length < 32) {
            bytes = secret.getBytes(StandardCharsets.UTF_8);
        }
        if (bytes.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET debe tener al menos 32 bytes");
        }
        return Keys.hmacShaKeyFor(bytes);
    }
}
