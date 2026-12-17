package com.gaselvolcan.pedido.client;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.gaselvolcan.pedido.exception.AccesoDenegadoException;
import com.gaselvolcan.pedido.exception.PedidoConflictoException;
import com.gaselvolcan.pedido.exception.ProductoNoEncontradoException;
import com.gaselvolcan.pedido.exception.ServicioNoDisponibleException;
import com.gaselvolcan.pedido.security.JwtService;

@Component
public class CatalogoClient {

    private final RestClient restClient;
    private final JwtService jwt;

    public CatalogoClient(
            @Value("${app.catalogo.url}") String url,
            @Value("${app.catalogo.timeout-ms:3000}") long timeoutMs,
            JwtService jwt) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(timeoutMs))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofMillis(timeoutMs));
        this.restClient = RestClient.builder()
                .baseUrl(url)
                .requestFactory(factory)
                .build();
        this.jwt = jwt;
    }

    public List<LineaStockResponse> reservarStock(List<LineaStockRequest> productos) {
        try {
            LineaStockResponse[] respuesta = restClient.post()
                    .uri("/api/productos/interno/reservar")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt.generarServicio())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new ReservarStockRequest(productos))
                    .retrieve()
                    .body(LineaStockResponse[].class);
            if (respuesta == null) {
                throw new ServicioNoDisponibleException();
            }
            return List.of(respuesta);
        } catch (RestClientResponseException error) {
            throw traducir(error);
        } catch (RestClientException error) {
            throw new ServicioNoDisponibleException();
        }
    }

    public void liberarStock(List<LineaStockRequest> productos) {
        try {
            restClient.post()
                    .uri("/api/productos/interno/liberar")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt.generarServicio())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new ReservarStockRequest(productos))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException error) {
            throw traducir(error);
        } catch (RestClientException error) {
            throw new ServicioNoDisponibleException();
        }
    }

    private RuntimeException traducir(RestClientResponseException error) {
        int estado = error.getStatusCode().value();
        if (estado == 404) {
            return new ProductoNoEncontradoException();
        }
        if (estado == 409) {
            return new PedidoConflictoException("Stock insuficiente para completar el pedido");
        }
        if (estado == 400) {
            return new PedidoConflictoException("La solicitud de productos no es válida");
        }
        if (estado == 401 || estado == 403) {
            return new AccesoDenegadoException();
        }
        return new ServicioNoDisponibleException();
    }
}
