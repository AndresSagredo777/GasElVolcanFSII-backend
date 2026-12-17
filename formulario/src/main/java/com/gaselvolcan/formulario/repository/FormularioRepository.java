package com.gaselvolcan.formulario.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.gaselvolcan.formulario.model.MensajeContacto;

public interface FormularioRepository extends JpaRepository<MensajeContacto, Long> {
    List<MensajeContacto> findAllByOrderByCreadoEnDesc();
}