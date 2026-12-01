package com.agrolab.cultivos_service.domain.model;

import com.agrolab.cultivos_service.domain.exception.ReglaNegocioException;

import java.time.LocalDateTime;

public record Lectura(Long id, Long cultivoId, double temperatura, double humedadAmbiental,
                      double humedadSuelo, LocalDateTime fecha) {

    /**
     * Crea una lectura nueva aplicando las reglas de negocio del dominio.
     */
    public static Lectura registrar(Long cultivoId, double temperatura, double humedadAmbiental,
                                    double humedadSuelo, LocalDateTime fecha) {
        if (humedadSuelo < 0 || humedadSuelo > 100)
            throw new ReglaNegocioException("La humedad del suelo debe estar entre 0 y 100 %.");
        if (humedadAmbiental < 0 || humedadAmbiental > 100)
            throw new ReglaNegocioException("La humedad ambiental debe estar entre 0 y 100 %.");
        if (temperatura < -30 || temperatura > 60)
            throw new ReglaNegocioException("La temperatura debe estar entre -30 y 60 °C.");
        return new Lectura(null, cultivoId, temperatura, humedadAmbiental, humedadSuelo, fecha);
    }
}