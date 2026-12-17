package com.gaselvolcan.usuarios.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

import com.gaselvolcan.usuarios.dto.AutenticarRequest;
import com.gaselvolcan.usuarios.dto.RegistroUsuarioRequest;
import com.gaselvolcan.usuarios.dto.RolRequest;
import com.gaselvolcan.usuarios.dto.UsuarioResponse;
import com.gaselvolcan.usuarios.model.Usuario;
import com.gaselvolcan.usuarios.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarios;

    private PasswordEncoder encoder;
    private UsuarioService service;

    @BeforeEach
    void setUp() {
        encoder = new BCryptPasswordEncoder();
        service = new UsuarioService(usuarios, encoder);
    }

    @Test
    void autenticaConCorreoNormalizado() {
        Usuario usuario = new Usuario(1L, "ana@test.cl", "Ana", "912345678", "Calle 1",
                encoder.encode("clave123"), "USER");
        when(usuarios.findByCorreoIgnoreCase("ana@test.cl")).thenReturn(Optional.of(usuario));

        UsuarioResponse res = service.autenticar(new AutenticarRequest("ANA@test.cl", "clave123"));

        assertEquals("ana@test.cl", res.correo());
        assertEquals("USER", res.rol());
    }

    @Test
    void rechazaClaveIncorrecta() {
        Usuario usuario = new Usuario(1L, "ana@test.cl", "Ana", null, null,
                encoder.encode("clave123"), "USER");
        when(usuarios.findByCorreoIgnoreCase("ana@test.cl")).thenReturn(Optional.of(usuario));

        assertThrows(BadCredentialsException.class,
                () -> service.autenticar(new AutenticarRequest("ana@test.cl", "otraClave")));
    }

    @Test
    void registraUsuarioComoUser() {
        when(usuarios.existsByCorreoIgnoreCase("nuevo@test.cl")).thenReturn(false);
        when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        UsuarioResponse res = service.registrar(
                new RegistroUsuarioRequest("Nuevo", "NUEVO@test.cl", "987654321", "Av. Principal 10", "clave1234"));

        assertEquals("USER", res.rol());
        assertEquals("nuevo@test.cl", res.correo());
    }

    @Test
    void rechazaCorreoDuplicado() {
        when(usuarios.existsByCorreoIgnoreCase("nuevo@test.cl")).thenReturn(true);

        assertThrows(CorreoYaRegistradoException.class,
                () -> service.registrar(
                        new RegistroUsuarioRequest("Nuevo", "nuevo@test.cl", null, null, "clave1234")));
    }

    @Test
    void impideQueUnAdministradorCambieSuPropioRol() {
        Usuario admin = new Usuario(1L, "admin@test.cl", "Admin", null, null, "hash", "ADMIN");
        when(usuarios.findById(1L)).thenReturn(Optional.of(admin));

        assertThrows(UsuarioConflictoException.class,
                () -> service.actualizarRol(1L, new RolRequest("USER"), "admin@test.cl"));
    }

    @Test
    void impideEliminarAlUltimoAdministrador() {
        Usuario admin = new Usuario(1L, "admin@test.cl", "Admin", null, null, "hash", "ADMIN");
        when(usuarios.findById(1L)).thenReturn(Optional.of(admin));
        when(usuarios.countByRol("ADMIN")).thenReturn(1L);

        assertThrows(UsuarioConflictoException.class, () -> service.eliminar(1L, "otro@test.cl"));
    }
}
