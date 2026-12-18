package com.gaselvolcan.usuarios.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.gaselvolcan.usuarios.dto.CrearUsuarioRequest;
import com.gaselvolcan.usuarios.dto.PerfilRequest;
import com.gaselvolcan.usuarios.dto.RolRequest;
import com.gaselvolcan.usuarios.dto.UsuarioResponse;
import com.gaselvolcan.usuarios.service.UsuarioService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/usuarios")
@SecurityRequirement(name = "bearerAuth")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @GetMapping
    public List<UsuarioResponse> listar() {
        return service.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse crear(@Valid @RequestBody CrearUsuarioRequest request) {
        return service.crear(request);
    }

    @GetMapping("/perfil")
    public UsuarioResponse perfil(Authentication autenticacion) {
        return service.perfil(autenticacion.getName());
    }

    @PutMapping("/perfil")
    public UsuarioResponse actualizarPerfilPropio(
            Authentication autenticacion,
            @Valid @RequestBody PerfilRequest request) {
        return service.actualizarPerfilPropio(autenticacion.getName(), request);
    }

    @GetMapping("/{id}")
    public UsuarioResponse buscar(@PathVariable Long id, Authentication autenticacion) {
        return service.buscar(id, autenticacion.getName(), esAdministrador(autenticacion));
    }

    @PutMapping("/{id}")
    public UsuarioResponse actualizarPerfil(
            @PathVariable Long id,
            Authentication autenticacion,
            @Valid @RequestBody PerfilRequest request) {
        return service.actualizarPerfil(id, request, autenticacion.getName(), esAdministrador(autenticacion));
    }

    @PatchMapping("/{id}/rol")
    public UsuarioResponse actualizarRol(
            @PathVariable Long id,
            Authentication autenticacion,
            @Valid @RequestBody RolRequest request) {
        return service.actualizarRol(id, request, autenticacion.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id, Authentication autenticacion) {
        service.eliminar(id, autenticacion.getName());
    }

    private boolean esAdministrador(Authentication autenticacion) {
        return autenticacion.getAuthorities().stream()
                .anyMatch(autoridad -> autoridad.getAuthority().equals("ROLE_ADMIN"));
    }
}
