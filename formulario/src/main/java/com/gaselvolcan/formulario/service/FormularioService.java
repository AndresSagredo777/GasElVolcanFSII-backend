package com.gaselvolcan.formulario.service;

import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gaselvolcan.formulario.dto.FormularioRequest;
import com.gaselvolcan.formulario.exception.FormularioNoEncontradoException;
import com.gaselvolcan.formulario.model.MensajeContacto;
import com.gaselvolcan.formulario.repository.FormularioRepository;

@Service
public class FormularioService {

    private final FormularioRepository repository;

    public FormularioService(FormularioRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public MensajeContacto crear(FormularioRequest req) {
        MensajeContacto entidad = new MensajeContacto();
        entidad.setNombre(req.nombre().trim());
        entidad.setEmail(req.email().trim().toLowerCase(Locale.ROOT));
        entidad.setAsunto(req.asunto() == null || req.asunto().isBlank()
                ? "Consulta General"
                : req.asunto().trim());
        entidad.setMensaje(req.mensaje().trim());
        return repository.save(entidad);
    }

    @Transactional(readOnly = true)
    public List<MensajeContacto> listarTodos() {
        return repository.findAllByOrderByCreadoEnDesc();
    }

    @Transactional
    public MensajeContacto marcarLeido(Long id) {
        MensajeContacto msg = repository.findById(id)
                .orElseThrow(() -> new FormularioNoEncontradoException(id));
        msg.setLeido(true);
        return repository.save(msg);
    }

    @Transactional
    public void eliminar(Long id) {
        MensajeContacto msg = repository.findById(id)
                .orElseThrow(() -> new FormularioNoEncontradoException(id));
        repository.delete(msg);
    }
}