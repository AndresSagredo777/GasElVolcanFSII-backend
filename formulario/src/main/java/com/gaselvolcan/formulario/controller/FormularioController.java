package com.gaselvolcan.formulario.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.gaselvolcan.formulario.dto.FormularioRequest;
import com.gaselvolcan.formulario.model.MensajeContacto;
import com.gaselvolcan.formulario.service.FormularioService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/formularios")
public class FormularioController {

    private final FormularioService service;

    public FormularioController(FormularioService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<MensajeContacto> enviar(@Valid @RequestBody FormularioRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(request));
    }

    @GetMapping
    @SecurityRequirement(name = "bearerAuth")
    public List<MensajeContacto> listar() {
        return service.listarTodos();
    }

    @PatchMapping("/{id}/leido")
    @SecurityRequirement(name = "bearerAuth")
    public MensajeContacto marcarLeido(@PathVariable Long id) {
        return service.marcarLeido(id);
    }

    @DeleteMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        service.eliminar(id);
    }
}