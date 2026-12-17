package com.gaselvolcan.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;

import com.gaselvolcan.auth.client.UsuarioRemoto;
import com.gaselvolcan.auth.client.UsuariosClient;
import com.gaselvolcan.auth.dto.LoginRequest;
import com.gaselvolcan.auth.dto.LoginResponse;
import com.gaselvolcan.auth.dto.RegistroRequest;
import com.gaselvolcan.auth.security.JwtService;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuariosClient usuarios;

    @Mock
    private JwtService jwt;

    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(usuarios, jwt);
    }

    @Test
    void loginExitosoRetornaTokenYDatos() {
        UsuarioRemoto usuario = new UsuarioRemoto(1L, "ana@test.cl", "Ana", "912345678", "Calle 1", "USER");
        when(usuarios.autenticar(new LoginRequest("ana@test.cl", "clave123"))).thenReturn(usuario);
        when(jwt.generar(1L, "ana@test.cl", "USER")).thenReturn("token-falso");

        LoginResponse res = service.login(new LoginRequest("ANA@test.cl", "clave123"));

        assertEquals("token-falso", res.token());
        assertEquals("ana@test.cl", res.correo());
        assertEquals("Ana", res.nombre());
        assertEquals("912345678", res.telefono());
        assertEquals("Calle 1", res.direccion());
        assertEquals("USER", res.rol());
    }

    @Test
    void loginClaveIncorrectaLanzaExcepcion() {
        when(usuarios.autenticar(new LoginRequest("ana@test.cl", "otraClave")))
                .thenThrow(new BadCredentialsException("Credenciales inválidas"));

        assertThrows(BadCredentialsException.class,
                () -> service.login(new LoginRequest("ana@test.cl", "otraClave")));
    }

    @Test
    void registrarNormalizaCorreoYCreaUsuario() {
        when(usuarios.registrar(any(RegistroRequest.class)))
                .thenReturn(new UsuarioRemoto(2L, "nuevo@test.cl", "Nuevo", "987654321", "Av. Principal 10", "USER"));
        when(jwt.generar(2L, "nuevo@test.cl", "USER")).thenReturn("token-registro");

        LoginResponse res = service.registrar(
                new RegistroRequest("Nuevo", "NUEVO@test.cl", "987654321", "Av. Principal 10", "clave1234"));

        assertNotNull(res.token());
        assertEquals("USER", res.rol());
        assertEquals("987654321", res.telefono());
        assertEquals("nuevo@test.cl", res.correo());
    }
}
