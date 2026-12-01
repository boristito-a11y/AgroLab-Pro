package com.agrolab.web_frontend.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
public class UsuarioClient {

    private final RestClient restClient;

    public UsuarioClient(@Value("${servicios.cultivos.url}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(HttpTiempos.de(5, 10)).build();
    }

    public List<Map<String, Object>> listarUsuarios() {
        return restClient.get()
                .uri("/api/usuarios")
                .retrieve()
                .body(new ParameterizedTypeReference<List<Map<String, Object>>>() {});
    }

    public void crearUsuario(Map<String, Object> body) {
        restClient.post()
                .uri("/api/usuarios")
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }

    public void eliminarUsuario(Long id) {
        restClient.delete()
                .uri("/api/usuarios/{id}", id)
                .retrieve()
                .toBodilessEntity();
    }

    public void actualizarUsuario(Long id, Map<String, Object> body) {
        restClient.put()
                .uri("/api/usuarios/{id}", id)
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }

    public Map<String, Object> buscarPorUsername(String username) {
        // Se solicita el hash de la credencial únicamente para validar el login.
        return restClient.get()
                .uri(uriBuilder -> uriBuilder.path("/api/usuarios/username/{username}")
                        .queryParam("credencial", true)
                        .build(username))
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});
    }
}