package com.gaselvolcan.formulario.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.gaselvolcan.formulario.dto.FormularioRequest;
import com.gaselvolcan.formulario.exception.FormularioNoEncontradoException;
import com.gaselvolcan.formulario.model.MensajeContacto;
import com.gaselvolcan.formulario.repository.FormularioRepository;

class FormularioServiceTest {

    private FormularioRepository repository;
    private FormularioService service;

    @BeforeEach
    void setUp() {
        repository = mock(FormularioRepository.class);
        service = new FormularioService(repository);
        when(repository.save(any(MensajeContacto.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void creaMensajeConCorreoNormalizadoYAsuntoPorDefecto() {
        MensajeContacto res = service.crear(new FormularioRequest(
                " Ana ", "ANA@TEST.CL", "  ", " Hola "));

        assertEquals("Ana", res.getNombre());
        assertEquals("ana@test.cl", res.getEmail());
        assertEquals("Consulta General", res.getAsunto());
        assertEquals("Hola", res.getMensaje());
        verify(repository).save(any(MensajeContacto.class));
    }

    @Test
    void marcaLeidoSinGuardarDeNuevo() {
        MensajeContacto mensaje = new MensajeContacto();
        mensaje.setId(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(mensaje));

        MensajeContacto res = service.marcarLeido(1L);

        assertTrue(res.isLeido());
        verify(repository, never()).save(any(MensajeContacto.class));
    }

    @Test
    void rechazaMensajeInexistente() {
        when(repository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(FormularioNoEncontradoException.class, () -> service.eliminar(9L));
    }
}
