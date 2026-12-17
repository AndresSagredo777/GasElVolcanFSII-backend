package com.gaselvolcan.pago.client;

import java.net.http.HttpClient;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.gaselvolcan.pago.exception.AccesoDenegadoException;
import com.gaselvolcan.pago.exception.PagoConflictoException;
import com.gaselvolcan.pago.exception.PedidoNoEncontradoException;
import com.gaselvolcan.pago.exception.ServicioNoDisponibleException;
import com.gaselvolcan.pago.security.JwtService;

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

    public PedidoCatalogo obtenerPedido(Long pedidoId, String authorization) {
        try {
            PedidoCatalogo pedido = restClient.get()
                    .uri("/api/pedidos/{id}", pedidoId)
                    .header(HttpHeaders.AUTHORIZATION, authorization)
                    .retrieve()
                    .body(PedidoCatalogo.class);
            if (pedido == null) {
                throw new ServicioNoDisponibleException();
            }
            return pedido;
        } catch (RestClientResponseException error) {
            throw traducir(error, pedidoId);
        } catch (RestClientException error) {
            throw new ServicioNoDisponibleException();
        }
    }

    public void actualizarPago(Long pedidoId, boolean pagado, String referenciaPago) {
        try {
            restClient.patch()
                    .uri("/api/pedidos/{id}/pago", pedidoId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt.generarServicio())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new PagoPedidoRequest(pagado, referenciaPago))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException error) {
            throw traducir(error, pedidoId);
        } catch (RestClientException error) {
            throw new ServicioNoDisponibleException();
        }
    }

    private RuntimeException traducir(RestClientResponseException error, Long pedidoId) {
        int estado = error.getStatusCode().value();
        if (estado == 404) {
            return new PedidoNoEncontradoException(pedidoId);
        }
        if (estado == 409 || estado == 400) {
            return new PagoConflictoException("El pedido no permite actualizar su estado de pago");
        }
        if (estado == 401 || estado == 403) {
            return new AccesoDenegadoException();
        }
        return new ServicioNoDisponibleException();
    }
}
