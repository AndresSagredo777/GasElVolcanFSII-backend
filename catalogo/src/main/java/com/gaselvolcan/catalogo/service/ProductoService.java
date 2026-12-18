package com.gaselvolcan.catalogo.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gaselvolcan.catalogo.dto.LineaStockRequest;
import com.gaselvolcan.catalogo.dto.LineaStockResponse;
import com.gaselvolcan.catalogo.dto.ProductoRequest;
import com.gaselvolcan.catalogo.dto.ReservarStockRequest;
import com.gaselvolcan.catalogo.exception.ProductoNoEncontradoException;
import com.gaselvolcan.catalogo.exception.StockInsuficienteException;
import com.gaselvolcan.catalogo.model.Producto;
import com.gaselvolcan.catalogo.repository.ProductoRepository;

@Service
public class ProductoService {

    private final ProductoRepository repository;

    public ProductoService(ProductoRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<Producto> listar(String categoria, Boolean oferta) {
        boolean tieneCategoria = categoria != null && !categoria.isBlank();

        if (tieneCategoria && oferta != null) {
            return repository.findByCategoriaIgnoreCaseAndOfertaOrderByIdAsc(categoria, oferta);
        }
        if (tieneCategoria) {
            return repository.findByCategoriaIgnoreCaseOrderByIdAsc(categoria);
        }
        if (oferta != null) {
            return repository.findByOfertaOrderByIdAsc(oferta);
        }
        return repository.findAllByOrderByIdAsc();
    }

    @Transactional(readOnly = true)
    public Producto buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ProductoNoEncontradoException(id));
    }

    @Transactional
    public Producto crear(ProductoRequest datos) {
        validarOferta(datos);
        Producto producto = new Producto();
        copiarDatos(producto, datos, false);
        return repository.save(producto);
    }

    @Transactional
    public Producto actualizar(Long id, ProductoRequest datos) {
        validarOferta(datos);
        Producto producto = buscar(id);
        copiarDatos(producto, datos, true);
        return repository.save(producto);
    }

    @Transactional
    public Producto ajustarStock(Long id, int delta) {
        Producto producto = repository.buscarPorIdParaActualizar(id)
                .orElseThrow(() -> new ProductoNoEncontradoException(id));

        int nuevoStock = producto.getStock() + delta;
        if (nuevoStock < 0) {
            throw new IllegalArgumentException("Stock insuficiente para el producto: " + producto.getNombre());
        }
        producto.setStock(nuevoStock);
        return repository.save(producto);
    }

    @Transactional
    public void eliminar(Long id) {
        repository.delete(buscar(id));
    }

    @Transactional
    public List<LineaStockResponse> reservarStock(ReservarStockRequest request) {
        Map<Long, Integer> cantidades = consolidar(request.productos());
        List<LineaStockResponse> lineas = new ArrayList<>();

        for (Map.Entry<Long, Integer> entrada : cantidades.entrySet()) {
            Producto producto = repository.buscarPorIdParaActualizar(entrada.getKey())
                    .orElseThrow(() -> new ProductoNoEncontradoException(entrada.getKey()));
            int cantidad = entrada.getValue();
            if (producto.getStock() < cantidad) {
                throw new StockInsuficienteException("Stock insuficiente para el producto: " + producto.getNombre());
            }

            long subtotal = Math.multiplyExact((long) producto.getPrecio(), cantidad);
            producto.setStock(producto.getStock() - cantidad);
            lineas.add(new LineaStockResponse(
                    producto.getId(),
                    producto.getCodigo(),
                    producto.getNombre(),
                    producto.getPrecio(),
                    cantidad,
                    subtotal));
        }
        return lineas;
    }

    @Transactional
    public void liberarStock(ReservarStockRequest request) {
        Map<Long, Integer> cantidades = consolidar(request.productos());
        for (Map.Entry<Long, Integer> entrada : cantidades.entrySet()) {
            repository.buscarPorIdParaActualizar(entrada.getKey()).ifPresent(producto ->
                    producto.setStock(Math.addExact(producto.getStock(), entrada.getValue())));
        }
    }

    private Map<Long, Integer> consolidar(List<LineaStockRequest> productos) {
        Map<Long, Integer> cantidades = new TreeMap<>();
        for (LineaStockRequest linea : productos) {
            int cantidad = Math.addExact(cantidades.getOrDefault(linea.productoId(), 0), linea.cantidad());
            if (cantidad > 100) {
                throw new IllegalArgumentException("La cantidad máxima por producto en un pedido es 100");
            }
            cantidades.put(linea.productoId(), cantidad);
        }
        return cantidades;
    }

    private void copiarDatos(Producto producto, ProductoRequest datos, boolean esActualizacion) {
        if (!esActualizacion || datos.codigo() != null) {
            producto.setCodigo(datos.codigo() == null || datos.codigo().isBlank() ? null : datos.codigo().trim());
        }
        producto.setNombre(datos.nombre().trim());
        producto.setCategoria(datos.categoria().trim());
        producto.setPrecio(datos.precio());
        producto.setStock(datos.stock());
        producto.setOferta(datos.oferta());
        producto.setImagen(datos.imagen().trim());
        producto.setDescripcion(datos.descripcion() == null ? null : datos.descripcion().trim());

        producto.setPrecioAnterior(datos.precioAnterior());
        producto.setDescuento(datos.descuento());
    }

    private void validarOferta(ProductoRequest datos) {
        if (Boolean.TRUE.equals(datos.oferta())) {
            if (datos.precioAnterior() == null || datos.precioAnterior() <= datos.precio()) {
                throw new IllegalArgumentException("Una oferta requiere un precio anterior mayor al precio actual");
            }
            if (datos.descuento() == null) {
                throw new IllegalArgumentException("Una oferta requiere informar el descuento");
            }
            int porcentajeCalculado = (int) Math.round(
                    (datos.precioAnterior() - (double) datos.precio()) * 100 / datos.precioAnterior());
            if (datos.descuento() != porcentajeCalculado) {
                throw new IllegalArgumentException("El descuento no coincide con los precios informados");
            }
        } else if (datos.precioAnterior() != null || datos.descuento() != null) {
            throw new IllegalArgumentException("Sin oferta, precio anterior y descuento deben ser nulos");
        }
    }
}
