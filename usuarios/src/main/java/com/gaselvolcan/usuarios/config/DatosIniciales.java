package com.gaselvolcan.usuarios.config;

import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.gaselvolcan.usuarios.model.Usuario;
import com.gaselvolcan.usuarios.repository.UsuarioRepository;

@Configuration
public class DatosIniciales {

    @Bean
    CommandLineRunner usuariosIniciales(
            UsuarioRepository repo,
            PasswordEncoder encoder,
            @Value("${app.admin.initial-email:}") String correoAdmin,
            @Value("${app.admin.initial-password:}") String passwordAdmin,
            @Value("${app.admin.initial-name:Administrador}") String nombreAdmin,
            @Value("${app.vendedor.initial-email:}") String correoVendedor,
            @Value("${app.vendedor.initial-password:}") String passwordVendedor,
            @Value("${app.vendedor.initial-name:Vendedor}") String nombreVendedor) {
        return args -> {
            crear(repo, encoder, correoAdmin, passwordAdmin, nombreAdmin, "ADMIN");
            crear(repo, encoder, correoVendedor, passwordVendedor, nombreVendedor, "VENDEDOR");
        };
    }

    private void crear(
            UsuarioRepository repo,
            PasswordEncoder encoder,
            String correo,
            String password,
            String nombre,
            String rol) {
        if (correo == null || correo.isBlank() || password == null || password.isBlank()) {
            return;
        }
        String correoNormalizado = correo.trim().toLowerCase(Locale.ROOT);
        if (repo.findByCorreoIgnoreCase(correoNormalizado).isPresent()) {
            return;
        }
        Usuario usuario = new Usuario();
        usuario.setCorreo(correoNormalizado);
        usuario.setNombre(nombre.trim());
        usuario.setPassword(encoder.encode(password));
        usuario.setRol(rol);
        repo.save(usuario);
    }
}
