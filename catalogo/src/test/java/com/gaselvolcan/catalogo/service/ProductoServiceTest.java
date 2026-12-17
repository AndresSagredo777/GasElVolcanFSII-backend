package com.gaselvolcan.catalogo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.gaselvolcan.catalogo.dto.LineaStockRequest;
import com.gaselvolcan.catalogo.dto.ProductoRequest;
import com.gaselvolcan.catalogo.dto.ReservarStockRequest;
import com.gaselvolcan.catalogo.exception.StockInsuficienteException;
import com.gaselvolcan.catalogo.model.Producto;
import com.gaselvolcan.catalogo.repository.ProductoRepository;

class ProductoServiceTest {
    private ProductoRepository repository;
    private ProductoService service;

    @BeforeEach
    void preparar() {
        repository = mock(ProductoRepository.class);
        service = new ProductoService(repository);
        when(repository.save(any(Producto.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    @Test
    void creaProductoConOfertaConsistente() {
        Producto producto = service.crear(new ProductoRequest("CL001", "Cilindro", "Gas", 11_000,
                12_000, 8, 5, true, "assets/cilindro.png", null));

        assertEquals("CL001", producto.getCodigo());
        assertEquals(8, producto.getDescuento());
        verify(repository).save(any(Producto.class));
    }

    @Test
    void rechazaDescuentoQueNoCoincideConLosPrecios() {
        assertThrows(IllegalArgumentException.class, () -> service.crear(new ProductoRequest(
                "CL001", "Cilindro", "Gas", 11_000, 12_000, 15, 5, true, "assets/cilindro.png", null)));
        verifyNoInteractions(repository);
    }

    @Test
    void rechazaPrecioAnteriorCuandoProductoNoEsOferta() {
        assertThrows(IllegalArgumentException.class, () -> service.crear(new ProductoRequest(
                null, "Cilindro", "Gas", 11_000, 12_000, null, 5, false, "assets/cilindro.png", null)));
        verifyNoInteractions(repository);
    }

    @Test
    void reservaStockYDevuelvePreciosDelCatalogo() {
        Producto producto = producto(1L, 11_000, 10);
        when(repository.buscarPorIdParaActualizar(1L)).thenReturn(Optional.of(producto));

        var lineas = service.reservarStock(
                new ReservarStockRequest(List.of(new LineaStockRequest(1L, 2))));

        assertEquals(8, producto.getStock());
        assertEquals(1, lineas.size());
        assertEquals(11_000, lineas.getFirst().precioUnitario());
        assertEquals(22_000L, lineas.getFirst().subtotal());
    }

    @Test
    void rechazaReservaCuandoNoHayStockSuficiente() {
        Producto producto = producto(1L, 11_000, 1);
        when(repository.buscarPorIdParaActualizar(1L)).thenReturn(Optional.of(producto));

        assertThrows(StockInsuficienteException.class, () -> service.reservarStock(
                new ReservarStockRequest(List.of(new LineaStockRequest(1L, 2)))));
        assertEquals(1, producto.getStock());
    }

    @Test
    void liberaStockDeProductosExistentes() {
        Producto producto = producto(1L, 11_000, 3);
        when(repository.buscarPorIdParaActualizar(1L)).thenReturn(Optional.of(producto));

        service.liberarStock(new ReservarStockRequest(List.of(new LineaStockRequest(1L, 2))));

        assertEquals(5, producto.getStock());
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
}
