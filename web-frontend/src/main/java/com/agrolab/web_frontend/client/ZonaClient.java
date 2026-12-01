package com.agrolab.web_frontend.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class ZonaClient {

    private final RestClient restClient;

    public ZonaClient(@Value("${servicios.cultivos.url}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(HttpTiempos.de(5, 10)).build();
    }

    // Listar todas (usado por el administrador)
    public List<Map<String, Object>> listarZonas() {
        return listarZonas(null);
    }

    // Listar solo las zonas del agricultor autenticado
    public List<Map<String, Object>> listarZonas(String usuario) {
        return restClient.get()
                .uri(uriBuilder -> {
                    uriBuilder.path("/api/zonas");
                    if (usuario != null && !usuario.isBlank()) {
                        uriBuilder.queryParam("usuario", usuario);
                    }
                    return uriBuilder.build();
                })
                .retrieve()
                .body(new ParameterizedTypeReference<List<Map<String, Object>>>() {});
    }

    public Map<String, Object> crearZona(String departamento, String provincia, double latitud, double longitud) {
        return crearZona(departamento, provincia, latitud, longitud, null);
    }

    public Map<String, Object> crearZona(String departamento, String provincia, double latitud,
                                         double longitud, String usuario) {
        Map<String, Object> body = new HashMap<>();
        body.put("departamento", departamento);
        body.put("provincia", provincia);
        body.put("latitud", latitud);
        body.put("longitud", longitud);
        if (usuario != null && !usuario.isBlank()) {
            body.put("usuario", usuario);
        }
        return restClient.post()
                .uri("/api/zonas")
                .body(body)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});
    }

    public void eliminarZona(Long id) {
        restClient.delete()
                .uri("/api/zonas/{id}", id)
                .retrieve()
                .toBodilessEntity();
    }

    public void actualizarZona(Long id, String departamento, String provincia, double latitud, double longitud) {
        Map<String, Object> body = Map.of(
                "departamento", departamento,
                "provincia", provincia,
                "latitud", latitud,
                "longitud", longitud
        );
        restClient.put()
                .uri("/api/zonas/{id}", id)
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }
}
