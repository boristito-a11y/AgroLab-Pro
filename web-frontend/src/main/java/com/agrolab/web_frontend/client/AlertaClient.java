package com.agrolab.web_frontend.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
public class AlertaClient {
    private final RestClient restClient;

    public AlertaClient(@Value("${servicios.cultivos.url}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(HttpTiempos.de(5, 10)).build();
    }

    public List<Map<String, Object>> listarAlertas() {
        return restClient.get().uri("/api/alertas").retrieve()
                .body(new ParameterizedTypeReference<List<Map<String, Object>>>() {});
    }

    public void crearAlerta(String mensaje, String provincia, String accion, String motivo) {
        Map<String, Object> body = Map.of(
                "mensaje", mensaje,
                "provincia", provincia,
                "accion", accion,
                "motivo", motivo
        );
        restClient.post().uri("/api/alertas").body(body).retrieve().toBodilessEntity();
    }

    public List<Map<String, Object>> listarParaUsuario(String usuario) {
        return restClient.get().uri("/api/alertas/usuario/{usuario}", usuario).retrieve()
                .body(new ParameterizedTypeReference<List<Map<String, Object>>>() {});
    }

    public long contarPendientes(String usuario) {
        Map<String, Object> respuesta = restClient.get()
                .uri("/api/alertas/usuario/{usuario}/pendientes", usuario).retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});
        if (respuesta == null || respuesta.get("pendientes") == null) {
            return 0;
        }
        return ((Number) respuesta.get("pendientes")).longValue();
    }

    public void marcarLeidas(String usuario) {
        restClient.post().uri("/api/alertas/usuario/{usuario}/leidas", usuario).retrieve().toBodilessEntity();
    }

    public void responder(Long alertaId, String usuario, boolean aceptada, String justificacion) {
        Map<String, Object> body = Map.of(
                "usuario", usuario,
                "aceptada", aceptada,
                "justificacion", justificacion == null ? "" : justificacion
        );
        restClient.post().uri("/api/alertas/{id}/responder", alertaId).body(body)
                .retrieve().toBodilessEntity();
    }

    public Map<String, Object> estadisticas() {
        return estadisticas(null);
    }

    public Map<String, Object> estadisticas(String mes) {
        if (mes == null || mes.isBlank()) {
            return restClient.get().uri("/api/alertas/estadisticas").retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});
        }
        return restClient.get().uri(uriBuilder -> uriBuilder
                        .path("/api/alertas/estadisticas")
                        .queryParam("mes", mes)
                        .build())
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});
    }

    public List<Map<String, Object>> historialUsuario(String usuario) {
        return restClient.get().uri("/api/alertas/usuario/{usuario}/historial", usuario).retrieve()
                .body(new ParameterizedTypeReference<List<Map<String, Object>>>() {});
    }
}
