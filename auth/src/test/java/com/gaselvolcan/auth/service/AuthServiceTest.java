package com.gaselvolcan.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.gaselvolcan.auth.dto.LoginRequest;
import com.gaselvolcan.auth.dto.LoginResponse;
import com.gaselvolcan.auth.dto.RegistroRequest;
import com.gaselvolcan.auth.model.Usuario;
import com.gaselvolcan.auth.repository.AuthRepository;
import com.gaselvolcan.auth.security.JwtService;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthRepository usuarios;

    @Mock
    private JwtService jwt;

    private PasswordEncoder encoder;
    private AuthService service;

    @BeforeEach
    void setUp() {
        encoder = new BCryptPasswordEncoder();
        service = new AuthService(usuarios, encoder, jwt);
    }

    @Test
    void loginExitosoRetornaTokenYDatos() {
        Usuario u = new Usuario(1L, "ana@test.cl", "Ana", "912345678", "Calle 1", encoder.encode("clave123"), "USER");
        when(usuarios.findByCorreo("ana@test.cl")).thenReturn(Optional.of(u));
        when(jwt.generar(u)).thenReturn("token-falso");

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
        Usuario u = new Usuario(1L, "ana@test.cl", "Ana", null, null, encoder.encode("clave123"), "USER");
        when(usuarios.findByCorreo("ana@test.cl")).thenReturn(Optional.of(u));

        assertThrows(BadCredentialsException.class,
                () -> service.login(new LoginRequest("ana@test.cl", "otraClave")));
    }

    @Test
    void registrarCreaUsuarioConRolUser() {
        when(usuarios.existsByCorreoIgnoreCase("nuevo@test.cl")).thenReturn(false);
        when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        when(jwt.generar(any(Usuario.class))).thenReturn("token-registro");

        LoginResponse res = service.registrar(
                new RegistroRequest("Nuevo", "nuevo@test.cl", "987654321", "Av. Principal 10", "clave1234"));

        assertNotNull(res.token());
        assertEquals("USER", res.rol());
        assertEquals("987654321", res.telefono());
    }
}