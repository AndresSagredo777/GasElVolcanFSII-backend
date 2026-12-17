package com.gaselvolcan.pago.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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

@ExtendWith(MockitoExtension.class)
class PagoServiceTest {

    @Mock
    private PagoRepository pagos;

    @Mock
    private CatalogoClient catalogo;

    private PagoService service;

    @BeforeEach
    void setUp() {
        service = new PagoService(pagos, catalogo);
    }

    @Test
    void dejaPagoEnEfectivoPendienteSinMarcarElPedido() {
        when(catalogo.obtenerPedido(7L, "Bearer token"))
                .thenReturn(new PedidoCatalogo(7L, "ana@test.cl", "RECIBIDO", 22_000L, false));
        when(pagos.findByPedidoId(7L)).thenReturn(Optional.empty());
        when(pagos.saveAndFlush(any(Pago.class))).thenAnswer(inv -> inv.getArgument(0));

        PagoResponse res = service.procesar(
                "ana@test.cl", "Bearer token", new CrearPagoRequest(7L, "efectivo"), false);

        assertEquals(EstadoPago.PENDIENTE, res.estado());
        assertEquals(MetodoPago.EFECTIVO, res.metodoPago());
        assertEquals(22_000L, res.monto());
        verify(catalogo, never()).actualizarPago(anyLong(), anyBoolean(), any());
    }

    @Test
    void apruebaPagoElectronicoyMarcaElPedido() {
        when(catalogo.obtenerPedido(7L, "Bearer token"))
                .thenReturn(new PedidoCatalogo(7L, "ana@test.cl", "RECIBIDO", 22_000L, false));
        when(pagos.findByPedidoId(7L)).thenReturn(Optional.empty());
        when(pagos.saveAndFlush(any(Pago.class))).thenAnswer(inv -> inv.getArgument(0));

        PagoResponse res = service.procesar(
                "ana@test.cl", "Bearer token", new CrearPagoRequest(7L, "DEBITO"), false);

        assertEquals(EstadoPago.APROBADO, res.estado());
        assertEquals(MetodoPago.DEBITO, res.metodoPago());
        verify(catalogo).actualizarPago(eq(7L), eq(true), anyString());
    }

    @Test
    void reutilizaPagoPendienteConElMismoMetodo() {
        Pago existente = new Pago();
        existente.setId(1L);
        existente.setPedidoId(7L);
        existente.setCorreoCliente("ana@test.cl");
        existente.setMonto(22_000L);
        existente.setMetodoPago(MetodoPago.EFECTIVO);
        existente.setEstado(EstadoPago.PENDIENTE);
        existente.setReferencia("PAG-1");
        existingTimestamps(existente);
        when(catalogo.obtenerPedido(7L, "Bearer token"))
                .thenReturn(new PedidoCatalogo(7L, "ana@test.cl", "RECIBIDO", 22_000L, false));
        when(pagos.findByPedidoId(7L)).thenReturn(Optional.of(existente));

        PagoResponse res = service.procesar(
                "ana@test.cl", "Bearer token", new CrearPagoRequest(7L, "EFECTIVO"), false);

        assertEquals("PAG-1", res.referencia());
        verify(pagos, never()).saveAndFlush(any(Pago.class));
    }

    @Test
    void rechazaPagoDePedidoCancelado() {
        when(catalogo.obtenerPedido(7L, "Bearer token"))
                .thenReturn(new PedidoCatalogo(7L, "ana@test.cl", "CANCELADO", 22_000L, false));

        assertThrows(PagoConflictoException.class, () -> service.procesar(
                "ana@test.cl", "Bearer token", new CrearPagoRequest(7L, "DEBITO"), false));
        verify(pagos, never()).saveAndFlush(any(Pago.class));
    }

    @Test
    void rechazaPagoDePedidoYaPagado() {
        when(catalogo.obtenerPedido(7L, "Bearer token"))
                .thenReturn(new PedidoCatalogo(7L, "ana@test.cl", "RECIBIDO", 22_000L, true));

        assertThrows(PagoConflictoException.class, () -> service.procesar(
                "ana@test.cl", "Bearer token", new CrearPagoRequest(7L, "DEBITO"), false));
    }

    @Test
    void noPermitePagarPedidoAjeno() {
        when(catalogo.obtenerPedido(7L, "Bearer token"))
                .thenReturn(new PedidoCatalogo(7L, "otro@test.cl", "RECIBIDO", 22_000L, false));

        assertThrows(PagoNoEncontradoException.class, () -> service.procesar(
                "ana@test.cl", "Bearer token", new CrearPagoRequest(7L, "DEBITO"), false));
    }

    @Test
    void confirmaPagoEnEfectivo() {
        Pago pago = pago(1L, 7L, EstadoPago.PENDIENTE, MetodoPago.EFECTIVO);
        when(pagos.findById(1L)).thenReturn(Optional.of(pago));

        PagoResponse res = service.confirmar(1L, "ana@test.cl", false);

        assertEquals(EstadoPago.APROBADO, res.estado());
        verify(catalogo).actualizarPago(7L, true, "PAG-1");
    }

    @Test
    void reembolsaPagoAprobado() {
        Pago pago = pago(1L, 7L, EstadoPago.APROBADO, MetodoPago.DEBITO);
        when(pagos.findById(1L)).thenReturn(Optional.of(pago));

        PagoResponse res = service.reembolsar(1L);

        assertEquals(EstadoPago.REEMBOLSADO, res.estado());
        verify(catalogo).actualizarPago(7L, false, null);
    }

    @Test
    void noPermiteConsultarPagoAjeno() {
        Pago pago = pago(1L, 7L, EstadoPago.APROBADO, MetodoPago.DEBITO);
        when(pagos.findById(1L)).thenReturn(Optional.of(pago));

        assertThrows(PagoNoEncontradoException.class, () -> service.buscar(1L, "otro@test.cl", false));
    }

    private Pago pago(Long id, Long pedidoId, EstadoPago estado, MetodoPago metodo) {
        Pago pago = new Pago();
        pago.setId(id);
        pago.setPedidoId(pedidoId);
        pago.setCorreoCliente("ana@test.cl");
        pago.setMonto(22_000L);
        pago.setMetodoPago(metodo);
        pago.setEstado(estado);
        pago.setReferencia("PAG-1");
        pago.setIntentos(1);
        existingTimestamps(pago);
        return pago;
    }

    private void existingTimestamps(Pago pago) {
        LocalDateTime ahora = LocalDateTime.now();
        pago.setCreadoEn(ahora);
        pago.setActualizadoEn(ahora);
    }
}
