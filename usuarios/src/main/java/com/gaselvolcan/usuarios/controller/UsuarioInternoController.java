package com.gaselvolcan.usuarios.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.gaselvolcan.usuarios.dto.AutenticarRequest;
import com.gaselvolcan.usuarios.dto.RegistroUsuarioRequest;
import com.gaselvolcan.usuarios.dto.UsuarioResponse;
import com.gaselvolcan.usuarios.service.UsuarioService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/usuarios/interno")
public class UsuarioInternoController {

    private final UsuarioService service;

    public UsuarioInternoController(UsuarioService service) {
        this.service = service;
    }

    @PostMapping("/autenticar")
    public UsuarioResponse autenticar(@Valid @RequestBody AutenticarRequest request) {
        return service.autenticar(request);
    }

    @PostMapping("/registrar")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse registrar(@Valid @RequestBody RegistroUsuarioRequest request) {
        return service.registrar(request);
    }
}
