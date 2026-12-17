package com.gaselvolcan.pago.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gaselvolcan.pago.client.CatalogoClient;
import com.gaselvolcan.pago.client.PedidoCatalogo;
import com.gaselvolcan.pago.dto.CrearPagoRequest;
import com.gaselvolcan.pago.dto.PagoResponse;
import com.gaselvolcan.pago.exception.PagoConflictoException;
import com.gaselvolcan.pago.exception.PagoNoEncontradoException;
import com.gaselvolcan.pago.model.EstadoPago;
import com.gaselvolcan.pago.model.MetodoPago;
import com.gaselvolcan.pago.model.Pago;
import com.gaselvolcan.pago.repository.PagoRepository;

@Service
public class PagoService {

    private final PagoRepository pagos;
    private final CatalogoClient catalogo;

    public PagoService(PagoRepository pagos, CatalogoClient catalogo) {
        this.pagos = pagos;
        this.catalogo = catalogo;
    }

    @Transactional
    public PagoResponse procesar(
            String correoCliente,
            String authorization,
            CrearPagoRequest request,
            boolean administrador) {
        PedidoCatalogo pedido = catalogo.obtenerPedido(request.pedidoId(), authorization);

        if (!administrador && !pedido.correoCliente().equalsIgnoreCase(correoCliente)) {
            throw new PagoNoEncontradoException(pedido.id());
        }
        if ("CANCELADO".equalsIgnoreCase(pedido.estado())) {
            throw new PagoConflictoException("No se puede pagar un pedido cancelado");
        }
        if (Boolean.TRUE.equals(pedido.pagado())) {
            throw new PagoConflictoException("El pedido ya está pagado");
        }
        if (pedido.total() == null || pedido.total() < 0) {
            throw new PagoConflictoException("El pedido no tiene un monto válido");
        }

        MetodoPago metodo = MetodoPago.desde(request.metodoPago());
        Pago pago = pagos.findByPedidoId(pedido.id()).orElse(null);

        if (pago != null && pago.getEstado() == EstadoPago.APROBADO) {
            throw new PagoConflictoException("El pedido ya tiene un pago aprobado");
        }
        if (pago != null && pago.getEstado() == EstadoPago.PENDIENTE
                && pago.getMetodoPago() == metodo) {
            return respuesta(pago);
        }

        LocalDateTime ahora = LocalDateTime.now();
        if (pago == null) {
            pago = new Pago();
            pago.setPedidoId(pedido.id());
            pago.setCorreoCliente(pedido.correoCliente());
            pago.setCreadoEn(ahora);
            pago.setIntentos(1);
        } else {
            pago.setIntentos(pago.getIntentos() + 1);
        }
        pago.setMonto(pedido.total());
        pago.setMetodoPago(metodo);
        pago.setEstado(EstadoPago.PENDIENTE);
        pago.setReferencia("PAG-" + UUID.randomUUID());
        pago.setActualizadoEn(ahora);
        pago = pagos.saveAndFlush(pago);

        if (metodo == MetodoPago.EFECTIVO) {
            return respuesta(pago);
        }

        catalogo.actualizarPago(pedido.id(), true, pago.getReferencia());
        pago.setEstado(EstadoPago.APROBADO);
        pago.setActualizadoEn(LocalDateTime.now());
        return respuesta(pago);
    }

    @Transactional(readOnly = true)
    public List<PagoResponse> listarTodos() {
        return pagos.findAllByOrderByCreadoEnDesc().stream().map(this::respuesta).toList();
    }

    @Transactional(readOnly = true)
    public List<PagoResponse> listarDelCliente(String correoCliente) {
        return pagos.findByCorreoClienteOrderByCreadoEnDesc(correoCliente)
                .stream().map(this::respuesta).toList();
    }

    @Transactional(readOnly = true)
    public PagoResponse buscar(Long id, String correoCliente, boolean privilegiado) {
        Pago pago = buscarEntidad(id);
        autorizar(pago, correoCliente, privilegiado);
        return respuesta(pago);
    }

    @Transactional(readOnly = true)
    public PagoResponse buscarPorPedido(Long pedidoId, String correoCliente, boolean privilegiado) {
        Pago pago = pagos.findByPedidoId(pedidoId)
                .orElseThrow(() -> new PagoNoEncontradoException(pedidoId));
        autorizar(pago, correoCliente, privilegiado);
        return respuesta(pago);
    }

    @Transactional
    public PagoResponse confirmar(Long id, String correoCliente, boolean privilegiado) {
        Pago pago = buscarEntidad(id);
        autorizar(pago, correoCliente, privilegiado);
        if (pago.getEstado() != EstadoPago.PENDIENTE) {
            throw new PagoConflictoException("Solo se pueden confirmar pagos pendientes");
        }

        catalogo.actualizarPago(pago.getPedidoId(), true, pago.getReferencia());
        pago.setEstado(EstadoPago.APROBADO);
        pago.setActualizadoEn(LocalDateTime.now());
        return respuesta(pago);
    }

    @Transactional
    public PagoResponse reembolsar(Long id) {
        Pago pago = buscarEntidad(id);
        if (pago.getEstado() != EstadoPago.APROBADO) {
            throw new PagoConflictoException("Solo se pueden reembolsar pagos aprobados");
        }

        catalogo.actualizarPago(pago.getPedidoId(), false, null);
        pago.setEstado(EstadoPago.REEMBOLSADO);
        pago.setActualizadoEn(LocalDateTime.now());
        return respuesta(pago);
    }

    private Pago buscarEntidad(Long id) {
        return pagos.findById(id).orElseThrow(() -> new PagoNoEncontradoException(id));
    }

    private void autorizar(Pago pago, String correoCliente, boolean privilegiado) {
        if (!privilegiado && !pago.getCorreoCliente().equalsIgnoreCase(correoCliente)) {
            throw new PagoNoEncontradoException(pago.getId());
        }
    }

    private PagoResponse respuesta(Pago pago) {
        return new PagoResponse(
                pago.getId(),
                pago.getPedidoId(),
                pago.getCorreoCliente(),
                pago.getMonto(),
                pago.getMetodoPago(),
                pago.getEstado(),
                pago.getReferencia(),
                pago.getIntentos(),
                pago.getCreadoEn(),
                pago.getActualizadoEn());
    }
}
