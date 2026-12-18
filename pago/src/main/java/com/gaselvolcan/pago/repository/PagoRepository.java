package com.gaselvolcan.pago.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gaselvolcan.pago.model.Pago;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    Optional<Pago> findByPedidoId(Long pedidoId);

    List<Pago> findByCorreoClienteOrderByCreadoEnDesc(String correoCliente);

    List<Pago> findAllByOrderByCreadoEnDesc();
}
