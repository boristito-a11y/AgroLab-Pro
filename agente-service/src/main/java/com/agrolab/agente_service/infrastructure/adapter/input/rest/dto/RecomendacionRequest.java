package com.agrolab.agente_service.infrastructure.adapter.input.rest.dto;

public record RecomendacionRequest(
        Long cultivoId,
        String tipoCultivo,
        String faseCultivo,
        double temperatura,
        double humedadAmbiental,
        double humedadSuelo,
        int horasDesdeUltimoRiego
) {}