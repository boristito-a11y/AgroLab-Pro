package com.agrolab.web_frontend.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class AgenteClient {

    private final RestClient restClient;

    public AgenteClient(@Value("${servicios.agente.url}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(HttpTiempos.de(5, 130)).build(); // el agente espera hasta 120 s al LLM
    }

    // Enviar datos y obtener la recomendación de la IA
    public Map<String, Object> obtenerRecomendacion(Long cultivoId, String tipo, String fase, 
                                                    double temp, double humAmb, double humSuelo, int horas) {
        Map<String, Object> body = Map.of(
                "cultivoId", cultivoId,
                "tipoCultivo", tipo,
                "faseCultivo", fase,
                "temperatura", temp,
                "humedadAmbiental", humAmb,
                "humedadSuelo", humSuelo,
                "horasDesdeUltimoRiego", horas
        );

        return restClient.post()
                .uri("/api/agente/recomendacion")
                .body(body)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});
    }

    // Obtener el historial completo
    public java.util.List<Map<String, Object>> obtenerHistorial() {
        return obtenerHistorial(null);
    }

    public java.util.List<Map<String, Object>> obtenerHistorial(String mes) {
        if (mes == null || mes.isBlank()) {
            return restClient.get()
                    .uri("/api/agente/historial")
                    .retrieve()
                    .body(new ParameterizedTypeReference<java.util.List<Map<String, Object>>>() {});
        }
        return restClient.get().uri(uriBuilder -> uriBuilder
                        .path("/api/agente/historial")
                        .queryParam("mes", mes)
                        .build())
                .retrieve()
                .body(new ParameterizedTypeReference<java.util.List<Map<String, Object>>>() {});
    }

    // Marcar una recomendación como ejecutada para evitar repetir la misma labor
    public Map<String, Object> marcarEjecutada(Long id) {
        return restClient.post()
                .uri("/api/agente/{id}/ejecutar", id)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});
    }

    // Rechazar una recomendacion indicando el motivo
    public Map<String, Object> rechazar(Long id, String justificacion) {
        Map<String, Object> body = Map.of("justificacion", justificacion == null ? "" : justificacion);
        return restClient.post()
                .uri("/api/agente/{id}/rechazar", id)
                .body(body)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});
    }
}
