package com.agrolab.web_frontend.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class CultivoClient {

    private final RestClient restClient;

    public CultivoClient(@Value("${servicios.cultivos.url}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(HttpTiempos.de(5, 10)).build();
    }

    // Listar todos (usado por el administrador)
    public List<Map<String, Object>> listarCultivos() {
        return listarCultivos(null);
    }

    // Listar solo los cultivos del agricultor autenticado
    public List<Map<String, Object>> listarCultivos(String usuario) {
        return restClient.get()
                .uri(uriBuilder -> {
                    uriBuilder.path("/api/cultivos");
                    if (usuario != null && !usuario.isBlank()) {
                        uriBuilder.queryParam("usuario", usuario);
                    }
                    return uriBuilder.build();
                })
                .retrieve()
                .body(new ParameterizedTypeReference<List<Map<String, Object>>>() {});
    }

    // Obtener uno solo por ID
    public Map<String, Object> obtenerCultivo(Long id) {
        return restClient.get()
                .uri("/api/cultivos/{id}", id)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});
    }

    // Crear (sin usuario, por compatibilidad)
    public void crearCultivo(String nombre, String tipo, String fase) {
        crearCultivo(nombre, tipo, fase, null);
    }

    // Crear asociado al agricultor autenticado
    public void crearCultivo(String nombre, String tipo, String fase, String usuario) {
        Map<String, Object> body = new HashMap<>();
        body.put("nombre", nombre);
        body.put("tipo", tipo);
        body.put("fase", fase);
        if (usuario != null && !usuario.isBlank()) {
            body.put("usuario", usuario);
        }

        restClient.post()
                .uri("/api/cultivos")
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }
}
