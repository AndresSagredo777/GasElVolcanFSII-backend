package com.gaselvolcan.pedido.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gaselvolcan.pedido.client.CatalogoClient;
import com.gaselvolcan.pedido.client.LineaStockRequest;
import com.gaselvolcan.pedido.client.LineaStockResponse;
import com.gaselvolcan.pedido.dto.ActualizarEstadoPedidoRequest;
import com.gaselvolcan.pedido.dto.ActualizarPagoPedidoRequest;
import com.gaselvolcan.pedido.dto.CrearPedidoRequest;
import com.gaselvolcan.pedido.dto.LineaPedidoRequest;
import com.gaselvolcan.pedido.dto.PedidoResponse;
import com.gaselvolcan.pedido.exception.PedidoConflictoException;
import com.gaselvolcan.pedido.exception.PedidoNoEncontradoException;
import com.gaselvolcan.pedido.model.DetallePedido;
import com.gaselvolcan.pedido.model.EstadoPedido;
import com.gaselvolcan.pedido.model.Pedido;
import com.gaselvolcan.pedido.repository.PedidoRepository;

@Service
public class PedidoService {
    private final PedidoRepository pedidos;
    private final CatalogoClient catalogo;

    public PedidoService(PedidoRepository pedidos, CatalogoClient catalogo) {
        this.pedidos = pedidos;
        this.catalogo = catalogo;
    }

    public PedidoResponse crear(String correoCliente, CrearPedidoRequest request) {
        Map<Long, Integer> cantidades = new TreeMap<>();
        for (LineaPedidoRequest linea : request.productos()) {
            int cantidad = Math.addExact(cantidades.getOrDefault(linea.productoId(), 0), linea.cantidad());
            if (cantidad > 100) {
                throw new IllegalArgumentException("La cantidad máxima por producto en un pedido es 100");
            }
            cantidades.put(linea.productoId(), cantidad);
        }

        List<LineaStockRequest> lineas = cantidades.entrySet().stream()
                .map(entrada -> new LineaStockRequest(entrada.getKey(), entrada.getValue()))
                .toList();
        List<LineaStockResponse> reservadas = catalogo.reservarStock(lineas);

        Pedido pedido = new Pedido();
        pedido.setCorreoCliente(correoCliente);
        pedido.setNombreDestinatario(request.nombreDestinatario().trim());
        pedido.setTelefono(request.telefono().trim());
        pedido.setDireccion(request.direccion().trim());
        pedido.setEstado(EstadoPedido.RECIBIDO);

        long total = 0;
        List<DetallePedido> detalles = new ArrayList<>();
        for (LineaStockResponse linea : reservadas) {
            long subtotal = linea.subtotal() == null
                    ? Math.multiplyExact((long) linea.precioUnitario(), linea.cantidad())
                    : linea.subtotal();
            total = Math.addExact(total, subtotal);

            DetallePedido detalle = new DetallePedido();
            detalle.setProductoId(linea.productoId());
            detalle.setCodigo(linea.codigo());
            detalle.setNombreProducto(linea.nombre());
            detalle.setPrecioUnitario(linea.precioUnitario());
            detalle.setCantidad(linea.cantidad());
            detalle.setSubtotal(subtotal);
            detalles.add(detalle);
        }
        pedido.setTotal(total);
        detalles.forEach(pedido::agregarDetalle);

        Pedido guardado;
        try {
            guardado = pedidos.saveAndFlush(pedido);
        } catch (RuntimeException error) {
            try {
                catalogo.liberarStock(lineas);
            } catch (RuntimeException ignored) {
            }
            throw error;
        }
        return convertir(guardado);
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> listarTodos() {
        return pedidos.findAllByOrderByCreadoEnDesc().stream().map(this::convertir).toList();
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> listarDelCliente(String correoCliente) {
        return pedidos.findByCorreoClienteOrderByCreadoEnDesc(correoCliente)
                .stream().map(this::convertir).toList();
    }

    @Transactional(readOnly = true)
    public PedidoResponse buscar(Long id, String correoCliente, boolean administrador) {
        Pedido pedido = buscarEntidad(id);
        if (!administrador && !Objects.equals(pedido.getCorreoCliente(), correoCliente)) {
            throw new PedidoNoEncontradoException(id);
        }
        return convertir(pedido);
    }

    @Transactional
    public PedidoResponse actualizarEstado(Long id, ActualizarEstadoPedidoRequest request) {
        Pedido pedido = buscarEntidad(id);
        EstadoPedido actual = pedido.getEstado();
        EstadoPedido nuevo = request.estado();
        if (!transicionPermitida(actual, nuevo)) {
            throw new PedidoConflictoException("No se permite cambiar el estado " + actual + " a " + nuevo);
        }
        if (nuevo == EstadoPedido.CANCELADO && pedido.isPagado()) {
            throw new PedidoConflictoException("No se puede cancelar un pedido pagado; primero reembolse el pago");
        }
        if (nuevo == EstadoPedido.CANCELADO) {
            catalogo.liberarStock(lineasStock(pedido));
        }
        pedido.setEstado(nuevo);
        return convertir(pedido);
    }

    @Transactional
    public PedidoResponse actualizarPago(Long id, ActualizarPagoPedidoRequest request) {
        Pedido pedido = buscarEntidad(id);
        if (Boolean.TRUE.equals(request.pagado())) {
            if (pedido.getEstado() == EstadoPedido.CANCELADO) {
                throw new PedidoConflictoException("No se puede pagar un pedido cancelado");
            }
            if (pedido.isPagado()) {
                if (Objects.equals(pedido.getReferenciaPago(), request.referenciaPago())) {
                    return convertir(pedido);
                }
                throw new PedidoConflictoException("El pedido ya está pagado");
            }
            if (request.referenciaPago() == null || request.referenciaPago().isBlank()) {
                throw new IllegalArgumentException("La referencia de pago es obligatoria");
            }
            pedido.setPagado(true);
            pedido.setPagadoEn(LocalDateTime.now());
            pedido.setReferenciaPago(request.referenciaPago().trim());
        } else if (pedido.isPagado()) {
            pedido.setPagado(false);
            pedido.setPagadoEn(null);
            pedido.setReferenciaPago(null);
        }
        return convertir(pedido);
    }

    private Pedido buscarEntidad(Long id) {
        return pedidos.findById(id).orElseThrow(() -> new PedidoNoEncontradoException(id));
    }

    private List<LineaStockRequest> lineasStock(Pedido pedido) {
        return pedido.getDetalles().stream()
                .map(detalle -> new LineaStockRequest(detalle.getProductoId(), detalle.getCantidad()))
                .toList();
    }

    private boolean transicionPermitida(EstadoPedido actual, EstadoPedido nuevo) {
        if (actual == nuevo) {
            return false;
        }
        return switch (actual) {
            case RECIBIDO -> nuevo == EstadoPedido.PREPARANDO || nuevo == EstadoPedido.CANCELADO;
            case PREPARANDO -> nuevo == EstadoPedido.DESPACHADO || nuevo == EstadoPedido.CANCELADO;
            case DESPACHADO -> nuevo == EstadoPedido.ENTREGADO;
            case ENTREGADO, CANCELADO -> false;
        };
    }

    private PedidoResponse convertir(Pedido pedido) {
        List<PedidoResponse.DetallePedidoResponse> lineas = pedido.getDetalles().stream()
                .map(detalle -> new PedidoResponse.DetallePedidoResponse(
                        detalle.getProductoId(), detalle.getCodigo(), detalle.getNombreProducto(),
                        detalle.getPrecioUnitario(), detalle.getCantidad(), detalle.getSubtotal()))
                .toList();
        return new PedidoResponse(pedido.getId(), pedido.getCorreoCliente(), pedido.getNombreDestinatario(),
                pedido.getTelefono(), pedido.getDireccion(), pedido.getEstado(), pedido.getTotal(),
                pedido.getCreadoEn(), lineas, pedido.isPagado(), pedido.getPagadoEn(), pedido.getReferenciaPago());
    }
}
