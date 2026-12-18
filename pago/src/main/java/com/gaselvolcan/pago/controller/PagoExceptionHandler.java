package com.gaselvolcan.pago.controller;

import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.gaselvolcan.pago.exception.AccesoDenegadoException;
import com.gaselvolcan.pago.exception.PagoConflictoException;
import com.gaselvolcan.pago.exception.PagoNoEncontradoException;
import com.gaselvolcan.pago.exception.PedidoNoEncontradoException;
import com.gaselvolcan.pago.exception.ServicioNoDisponibleException;

@RestControllerAdvice
public class PagoExceptionHandler {

    @ExceptionHandler({PagoNoEncontradoException.class, PedidoNoEncontradoException.class})
    public ResponseEntity<Map<String, String>> noEncontrado(RuntimeException error) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", error.getMessage()));
    }

    @ExceptionHandler(PagoConflictoException.class)
    public ResponseEntity<Map<String, String>> conflicto(PagoConflictoException error) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("error", error.getMessage()));
    }

    @ExceptionHandler(AccesoDenegadoException.class)
    public ResponseEntity<Map<String, String>> accesoDenegado(AccesoDenegadoException error) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", error.getMessage()));
    }

    @ExceptionHandler(ServicioNoDisponibleException.class)
    public ResponseEntity<Map<String, String>> servicioNoDisponible(ServicioNoDisponibleException error) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("error", error.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> datosInvalidos(MethodArgumentNotValidException error) {
        String mensaje = error.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(campo -> campo.getField() + ": " + campo.getDefaultMessage())
                .orElse("Datos inválidos");
        return ResponseEntity.badRequest().body(Map.of("error", mensaje));
    }

    @ExceptionHandler({IllegalArgumentException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<Map<String, String>> solicitudInvalida(Exception error) {
        String mensaje = error instanceof IllegalArgumentException && error.getMessage() != null
                ? error.getMessage()
                : "La solicitud contiene datos inválidos";
        return ResponseEntity.badRequest().body(Map.of("error", mensaje));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> conflictoIntegridad() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("error", "Los datos entran en conflicto con un registro existente"));
    }
}
