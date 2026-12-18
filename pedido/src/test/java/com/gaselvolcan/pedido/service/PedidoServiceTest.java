package com.gaselvolcan.pedido.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.gaselvolcan.pedido.client.CatalogoClient;
import com.gaselvolcan.pedido.client.LineaStockResponse;
import com.gaselvolcan.pedido.dto.ActualizarEstadoPedidoRequest;
import com.gaselvolcan.pedido.dto.ActualizarPagoPedidoRequest;
import com.gaselvolcan.pedido.dto.CrearPedidoRequest;
import com.gaselvolcan.pedido.dto.LineaPedidoRequest;
import com.gaselvolcan.pedido.exception.PedidoConflictoException;
import com.gaselvolcan.pedido.exception.PedidoNoEncontradoException;
import com.gaselvolcan.pedido.model.DetallePedido;
import com.gaselvolcan.pedido.model.EstadoPedido;
import com.gaselvolcan.pedido.model.Pedido;
import com.gaselvolcan.pedido.repository.PedidoRepository;

class PedidoServiceTest {
    private PedidoRepository pedidos;
    private CatalogoClient catalogo;
    private PedidoService service;

    @BeforeEach
    void preparar() {
        pedidos = mock(PedidoRepository.class);
        catalogo = mock(CatalogoClient.class);
        service = new PedidoService(pedidos, catalogo);
    }

    @Test
    void creaPedidoConPreciosDelCatalogoYReservaStock() {
        when(catalogo.reservarStock(anyList())).thenReturn(List.of(
                new LineaStockResponse(1L, "CL001", "Cilindro", 11_000, 2, 22_000L)));
        when(pedidos.saveAndFlush(any(Pedido.class))).thenAnswer(invocacion -> {
            Pedido pedido = invocacion.getArgument(0);
            pedido.setId(7L);
            return pedido;
        });

        var respuesta = service.crear("cliente@example.com", request(1L, 2));

        assertEquals(7L, respuesta.id());
        assertEquals(22_000L, respuesta.total());
        assertEquals(EstadoPedido.RECIBIDO, respuesta.estado());
        assertFalse(respuesta.pagado());
        assertEquals(11_000, respuesta.productos().getFirst().precioUnitario());
        verify(catalogo).reservarStock(anyList());
    }

    @Test
    void rechazaPedidoCuandoElCatalogoInformaStockInsuficiente() {
        when(catalogo.reservarStock(anyList()))
                .thenThrow(new PedidoConflictoException("Stock insuficiente"));

        assertThrows(PedidoConflictoException.class,
                () -> service.crear("cliente@example.com", request(1L, 2)));
        verify(pedidos, never()).saveAndFlush(any(Pedido.class));
    }

    @Test
    void liberaStockSiFallaElGuardadoDelPedido() {
        when(catalogo.reservarStock(anyList())).thenReturn(List.of(
                new LineaStockResponse(1L, "CL001", "Cilindro", 11_000, 2, 22_000L)));
        when(pedidos.saveAndFlush(any(Pedido.class))).thenThrow(new RuntimeException("fallo"));

        assertThrows(RuntimeException.class,
                () -> service.crear("cliente@example.com", request(1L, 2)));
        verify(catalogo).liberarStock(anyList());
    }

    @Test
    void cancelarPedidoPrevioAlDespachoRestauraStock() {
        Pedido pedido = pedido(7L, EstadoPedido.RECIBIDO, false);
        detalle(1L, 2, 22_000L, pedido);
        when(pedidos.findById(7L)).thenReturn(Optional.of(pedido));

        var respuesta = service.actualizarEstado(7L, new ActualizarEstadoPedidoRequest(EstadoPedido.CANCELADO));

        assertEquals(EstadoPedido.CANCELADO, respuesta.estado());
        verify(catalogo).liberarStock(anyList());
    }

    @Test
    void noPermiteCancelarPedidoPagado() {
        Pedido pedido = pedido(7L, EstadoPedido.RECIBIDO, true);
        when(pedidos.findById(7L)).thenReturn(Optional.of(pedido));

        assertThrows(PedidoConflictoException.class,
                () -> service.actualizarEstado(7L, new ActualizarEstadoPedidoRequest(EstadoPedido.CANCELADO)));
    }

    @Test
    void marcaPedidoComoPagado() {
        Pedido pedido = pedido(7L, EstadoPedido.RECIBIDO, false);
        when(pedidos.findById(7L)).thenReturn(Optional.of(pedido));

        var respuesta = service.actualizarPago(7L, new ActualizarPagoPedidoRequest(true, "PAG-1"));

        assertTrue(respuesta.pagado());
        assertEquals("PAG-1", respuesta.referenciaPago());
    }

    @Test
    void reiteraPagoConLaMismaReferencia() {
        Pedido pedido = pedido(7L, EstadoPedido.RECIBIDO, true);
        pedido.setReferenciaPago("PAG-1");
        when(pedidos.findById(7L)).thenReturn(Optional.of(pedido));

        var respuesta = service.actualizarPago(7L, new ActualizarPagoPedidoRequest(true, "PAG-1"));

        assertTrue(respuesta.pagado());
        assertEquals("PAG-1", respuesta.referenciaPago());
    }

    @Test
    void noPermiteQueUnClienteConsultePedidoAjeno() {
        Pedido pedido = pedido(7L, EstadoPedido.RECIBIDO, false);
        pedido.setCorreoCliente("dueno@example.com");
        when(pedidos.findById(7L)).thenReturn(Optional.of(pedido));

        assertThrows(PedidoNoEncontradoException.class,
                () -> service.buscar(7L, "otro@example.com", false));
    }

    private CrearPedidoRequest request(Long productoId, int cantidad) {
        return new CrearPedidoRequest("Cliente", "912345678", "Calle 1",
                List.of(new LineaPedidoRequest(productoId, cantidad)));
    }

    private Pedido pedido(Long id, EstadoPedido estado, boolean pagado) {
        Pedido pedido = new Pedido();
        pedido.setId(id);
        pedido.setEstado(estado);
        pedido.setPagado(pagado);
        pedido.setTotal(22_000L);
        pedido.setCorreoCliente("cliente@example.com");
        return pedido;
    }

    private void detalle(Long productoId, int cantidad, long subtotal, Pedido pedido) {
        DetallePedido detalle = new DetallePedido();
        detalle.setProductoId(productoId);
        detalle.setNombreProducto("Cilindro");
        detalle.setPrecioUnitario(11_000);
        detalle.setCantidad(cantidad);
        detalle.setSubtotal(subtotal);
        pedido.agregarDetalle(detalle);
    }
}
