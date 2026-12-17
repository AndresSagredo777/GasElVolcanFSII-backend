package com.gaselvolcan.catalogo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.gaselvolcan.catalogo.dto.ActualizarEstadoPedidoRequest;
import com.gaselvolcan.catalogo.dto.ActualizarPagoPedidoRequest;
import com.gaselvolcan.catalogo.dto.CrearPedidoRequest;
import com.gaselvolcan.catalogo.dto.LineaPedidoRequest;
import com.gaselvolcan.catalogo.model.DetallePedido;
import com.gaselvolcan.catalogo.model.EstadoPedido;
import com.gaselvolcan.catalogo.model.Pedido;
import com.gaselvolcan.catalogo.model.Producto;
import com.gaselvolcan.catalogo.repository.PedidoRepository;
import com.gaselvolcan.catalogo.repository.ProductoRepository;

class PedidoServiceTest {
    private PedidoRepository pedidos;
    private ProductoRepository productos;
    private PedidoService service;

    @BeforeEach
    void preparar() {
        pedidos = mock(PedidoRepository.class);
        productos = mock(ProductoRepository.class);
        service = new PedidoService(pedidos, productos);
        when(pedidos.save(any(Pedido.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    @Test
    void creaPedidoConPreciosDelServidorYReservaStock() {
        Producto producto = producto(1L, 11_000, 8);
        when(productos.buscarPorIdParaActualizar(1L)).thenReturn(Optional.of(producto));

        var respuesta = service.crear("cliente@example.com", request(1L, 2));

        assertEquals(22_000L, respuesta.total());
        assertEquals(EstadoPedido.RECIBIDO, respuesta.estado());
        assertFalse(respuesta.pagado());
        assertEquals(6, producto.getStock());
        assertEquals(11_000, respuesta.productos().getFirst().precioUnitario());
        verify(pedidos).save(any(Pedido.class));
    }

    @Test
    void rechazaPedidoCuandoNoHayStockSuficiente() {
        Producto producto = producto(1L, 11_000, 1);
        when(productos.buscarPorIdParaActualizar(1L)).thenReturn(Optional.of(producto));

        assertThrows(PedidoConflictoException.class,
                () -> service.crear("cliente@example.com", request(1L, 2)));
        assertEquals(1, producto.getStock());
    }

    @Test
    void cancelarPedidoPrevioAlDespachoRestauraStock() {
        Producto producto = producto(1L, 11_000, 3);
        Pedido pedido = pedido(7L, EstadoPedido.RECIBIDO, false);
        DetallePedido detalle = detalle(1L, 2, 22_000L);
        pedido.agregarDetalle(detalle);
        when(pedidos.findById(7L)).thenReturn(Optional.of(pedido));
        when(productos.buscarPorIdParaActualizar(1L)).thenReturn(Optional.of(producto));

        var respuesta = service.actualizarEstado(7L, new ActualizarEstadoPedidoRequest(EstadoPedido.CANCELADO));

        assertEquals(EstadoPedido.CANCELADO, respuesta.estado());
        assertEquals(5, producto.getStock());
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
        pedido.setCorreoCliente("dueño@example.com");
        when(pedidos.findById(7L)).thenReturn(Optional.of(pedido));

        assertThrows(PedidoNoEncontradoException.class,
                () -> service.buscar(7L, "otro@example.com", false));
    }

    private CrearPedidoRequest request(Long productoId, int cantidad) {
        return new CrearPedidoRequest("Cliente", "912345678", "Calle 1",
                List.of(new LineaPedidoRequest(productoId, cantidad)));
    }

    private Producto producto(Long id, int precio, int stock) {
        Producto producto = new Producto();
        producto.setId(id);
        producto.setCodigo("CL001");
        producto.setNombre("Cilindro");
        producto.setPrecio(precio);
        producto.setStock(stock);
        return producto;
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

    private DetallePedido detalle(Long productoId, int cantidad, long subtotal) {
        DetallePedido detalle = new DetallePedido();
        detalle.setProductoId(productoId);
        detalle.setNombreProducto("Cilindro");
        detalle.setPrecioUnitario(11_000);
        detalle.setCantidad(cantidad);
        detalle.setSubtotal(subtotal);
        return detalle;
    }
}
