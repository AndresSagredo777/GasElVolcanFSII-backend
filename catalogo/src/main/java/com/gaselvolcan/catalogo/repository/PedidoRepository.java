package com.gaselvolcan.catalogo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.gaselvolcan.catalogo.model.Pedido;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    @EntityGraph(attributePaths = "detalles")
    List<Pedido> findAllByOrderByCreadoEnDesc();

    @EntityGraph(attributePaths = "detalles")
    List<Pedido> findByCorreoClienteOrderByCreadoEnDesc(String correoCliente);

    @Override
    @EntityGraph(attributePaths = "detalles")
    Optional<Pedido> findById(Long id);
}
