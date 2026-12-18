package com.gaselvolcan.catalogo.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.gaselvolcan.catalogo.dto.LineaStockResponse;
import com.gaselvolcan.catalogo.dto.ReservarStockRequest;
import com.gaselvolcan.catalogo.service.ProductoService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/productos/interno")
@SecurityRequirement(name = "bearerAuth")
public class ProductoInternoController {

    private final ProductoService service;

    public ProductoInternoController(ProductoService service) {
        this.service = service;
    }

    @PostMapping("/reservar")
    public List<LineaStockResponse> reservar(@Valid @RequestBody ReservarStockRequest request) {
        return service.reservarStock(request);
    }

    @PostMapping("/liberar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void liberar(@Valid @RequestBody ReservarStockRequest request) {
        service.liberarStock(request);
    }
}
