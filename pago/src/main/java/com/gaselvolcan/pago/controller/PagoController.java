package com.gaselvolcan.pago.controller;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.gaselvolcan.pago.dto.CrearPagoRequest;
import com.gaselvolcan.pago.dto.PagoResponse;
import com.gaselvolcan.pago.service.PagoService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/pagos")
@SecurityRequirement(name = "bearerAuth")
public class PagoController {

    private final PagoService service;

    public PagoController(PagoService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PagoResponse procesar(
            Authentication autenticacion,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @Valid @RequestBody CrearPagoRequest request) {
        return service.procesar(
                autenticacion.getName(),
                authorization,
                request,
                esAdministrador(autenticacion));
    }

    @GetMapping("/mis-pagos")
    public List<PagoResponse> misPagos(Authentication autenticacion) {
        return service.listarDelCliente(autenticacion.getName());
    }

    @GetMapping
    public List<PagoResponse> listarTodos() {
        return service.listarTodos();
    }

    @GetMapping("/pedido/{pedidoId}")
    public PagoResponse buscarPorPedido(@PathVariable Long pedidoId, Authentication autenticacion) {
        return service.buscarPorPedido(pedidoId, autenticacion.getName(), puedeGestionar(autenticacion));
    }

    @GetMapping("/{id}")
    public PagoResponse buscar(@PathVariable Long id, Authentication autenticacion) {
        return service.buscar(id, autenticacion.getName(), puedeGestionar(autenticacion));
    }

    @PatchMapping("/{id}/confirmar")
    public PagoResponse confirmar(@PathVariable Long id, Authentication autenticacion) {
        return service.confirmar(id, autenticacion.getName(), puedeGestionar(autenticacion));
    }

    @PatchMapping("/{id}/reembolsar")
    public PagoResponse reembolsar(@PathVariable Long id) {
        return service.reembolsar(id);
    }

    private boolean esAdministrador(Authentication autenticacion) {
        return autenticacion.getAuthorities().stream()
                .anyMatch(autoridad -> autoridad.getAuthority().equals("ROLE_ADMIN"));
    }

    private boolean puedeGestionar(Authentication autenticacion) {
        return autenticacion.getAuthorities().stream()
                .anyMatch(autoridad -> autoridad.getAuthority().equals("ROLE_ADMIN")
                        || autoridad.getAuthority().equals("ROLE_VENDEDOR"));
    }
}
