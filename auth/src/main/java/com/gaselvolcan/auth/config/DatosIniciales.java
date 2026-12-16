package com.gaselvolcan.auth.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.gaselvolcan.auth.model.Usuario;
import com.gaselvolcan.auth.repository.AuthRepository;

@Configuration
public class DatosIniciales {

    @Bean
    CommandLineRunner usuarioInicial(
            AuthRepository repo,
            PasswordEncoder encoder,
            @Value("${app.admin.initial-email:admin@gaselvolcan.cl}") String correo,
            @Value("${app.admin.initial-password:admin123}") String password,
            @Value("${app.admin.initial-name:Administrador}") String nombre) {
        return args -> {
            if (correo != null && !correo.isBlank() && password != null && !password.isBlank()) {
                String correoAdmin = correo.trim().toLowerCase(java.util.Locale.ROOT);
                if (repo.findByCorreo(correoAdmin).isEmpty()) {
                    Usuario admin = new Usuario();
                    admin.setCorreo(correoAdmin);
                    admin.setNombre(nombre.trim());
                    admin.setPassword(encoder.encode(password));
                    admin.setRol("ADMIN");
                    repo.save(admin);
                }
            }

            String correoVendedor = "vendedor@gaselvolcan.cl";
            if (repo.findByCorreo(correoVendedor).isEmpty()) {
                Usuario vendedor = new Usuario();
                vendedor.setCorreo(correoVendedor);
                vendedor.setNombre("Vendedor Local");
                vendedor.setPassword(encoder.encode("vendedor123"));
                vendedor.setRol("VENDEDOR");
                repo.save(vendedor);
            }
        };
    }
}