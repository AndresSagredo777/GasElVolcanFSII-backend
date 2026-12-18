package com.gaselvolcan.auth.security;

import java.nio.charset.StandardCharsets;
import java.util.Date;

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

    @Value("${app.jwt.issuer:gaselvolcan-auth}")
    private String issuer;

    @Value("${app.jwt.expiration-ms}")
    private long expirationMs;

    @Value("${app.jwt.service-expiration-ms:60000}")
    private long serviceExpirationMs;

    private SecretKey clave;
    private JwtParser parser;

    @PostConstruct
    void inicializar() {
        clave = crearClave();
        parser = Jwts.parser()
                .verifyWith(clave)
                .requireIssuer(issuer)
                .build();
    }

    public String generar(Long id, String correo, String rol) {
        Date ahora = new Date();
        return Jwts.builder()
                .issuer(issuer)
                .subject(correo)
                .claim("uid", id)
                .claim("rol", rol)
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + expirationMs))
                .signWith(clave)
                .compact();
    }

    public String generarServicio() {
        Date ahora = new Date();
        return Jwts.builder()
                .issuer(issuer)
                .subject("gaselvolcan-auth")
                .claim("rol", "SERVICE")
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + serviceExpirationMs))
                .signWith(clave)
                .compact();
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
