package com.agrolab.agente_service.domain.model;

import com.agrolab.agente_service.domain.exception.AgenteException;

public record DatosLectura(
        Long cultivoId,
        String tipoCultivo,
        String faseCultivo,
        double temperatura,
        double humedadAmbiental,
        double humedadSuelo,
        int horasDesdeUltimoRiego
) {
    /**
     * Reglas de negocio del dominio: el agente solo razona con datos fisicamente posibles.
     */
    public DatosLectura {
        if (humedadSuelo < 0 || humedadSuelo > 100)
            throw new AgenteException("La humedad del suelo debe estar entre 0 y 100 %.");
        if (humedadAmbiental < 0 || humedadAmbiental > 100)
            throw new AgenteException("La humedad ambiental debe estar entre 0 y 100 %.");
        if (temperatura < -30 || temperatura > 60)
            throw new AgenteException("La temperatura debe estar entre -30 y 60 °C.");
        if (horasDesdeUltimoRiego < 0)
            throw new AgenteException("Las horas desde el ultimo riego no pueden ser negativas.");
    }
}