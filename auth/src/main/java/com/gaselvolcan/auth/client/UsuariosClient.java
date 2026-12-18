package com.gaselvolcan.auth.client;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.function.Supplier;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.gaselvolcan.auth.dto.LoginRequest;
import com.gaselvolcan.auth.dto.RegistroRequest;
import com.gaselvolcan.auth.security.JwtService;
import com.gaselvolcan.auth.service.CorreoYaRegistradoException;
import com.gaselvolcan.auth.service.ServicioNoDisponibleException;

@Component
public class UsuariosClient {

    private final RestClient restClient;
    private final JwtService jwt;

    public UsuariosClient(
            @Value("${app.usuarios.url}") String url,
            @Value("${app.usuarios.timeout-ms:3000}") long timeoutMs,
            JwtService jwt) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(timeoutMs))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofMillis(timeoutMs));
        this.restClient = RestClient.builder()
                .baseUrl(url)
                .requestFactory(factory)
                .build();
        this.jwt = jwt;
    }

    public UsuarioRemoto autenticar(LoginRequest request) {
        return ejecutar(() -> restClient.post()
                .uri("/api/usuarios/interno/autenticar")
                .header("Authorization", "Bearer " + jwt.generarServicio())
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(UsuarioRemoto.class));
    }

    public UsuarioRemoto registrar(RegistroRequest request) {
        return ejecutar(() -> restClient.post()
                .uri("/api/usuarios/interno/registrar")
                .header("Authorization", "Bearer " + jwt.generarServicio())
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(UsuarioRemoto.class));
    }

    private UsuarioRemoto ejecutar(Supplier<UsuarioRemoto> llamada) {
        try {
            UsuarioRemoto usuario = llamada.get();
            if (usuario == null) {
                throw new ServicioNoDisponibleException();
            }
            return usuario;
        } catch (RestClientResponseException error) {
            int estado = error.getStatusCode().value();
            if (estado == HttpStatus.UNAUTHORIZED.value()) {
                throw new BadCredentialsException("Credenciales inválidas");
            }
            if (estado == HttpStatus.CONFLICT.value()) {
                throw new CorreoYaRegistradoException();
            }
            if (estado == HttpStatus.BAD_REQUEST.value()) {
                throw new IllegalArgumentException("La solicitud contiene datos inválidos");
            }
            throw new ServicioNoDisponibleException();
        } catch (RestClientException error) {
            throw new ServicioNoDisponibleException();
        }
    }
}
