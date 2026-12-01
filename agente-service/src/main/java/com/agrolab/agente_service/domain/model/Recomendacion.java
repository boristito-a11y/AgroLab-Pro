package com.agrolab.agente_service.domain.model;

import java.time.LocalDateTime;

public record Recomendacion(
        Long id,
        Long cultivoId,
        String tipoCultivo,
        String faseCultivo,
        double temperatura,
        double humedadAmbiental,
        double humedadSuelo,
        String recomendacion,
        String accionSugerida, // "Regar", "Ventilar", "Proteger del Sol", "Tapar", "Esperar"
        LocalDateTime fecha,
        boolean ejecutada,
        boolean accionRepetida,
        String advertencia,
        String estado,          // PENDIENTE, EJECUTADA, RECHAZADA
        String justificacion
) {

    /**
     * Constructor de compatibilidad para el motor experto y el adaptador de Gemini.
     */
    public Recomendacion(Long id,
                         Long cultivoId,
                         String tipoCultivo,
                         String faseCultivo,
                         double temperatura,
                         double humedadAmbiental,
                         double humedadSuelo,
                         String recomendacion,
                         String accionSugerida,
                         LocalDateTime fecha) {
        this(id, cultivoId, tipoCultivo, faseCultivo, temperatura, humedadAmbiental,
                humedadSuelo, recomendacion, accionSugerida, fecha, false, false, null,
                "PENDIENTE", null);
    }

    /**
     * Constructor de compatibilidad para el flujo anterior (sin estado explicito).
     */
    public Recomendacion(Long id,
                         Long cultivoId,
                         String tipoCultivo,
                         String faseCultivo,
                         double temperatura,
                         double humedadAmbiental,
                         double humedadSuelo,
                         String recomendacion,
                         String accionSugerida,
                         LocalDateTime fecha,
                         boolean ejecutada,
                         boolean accionRepetida,
                         String advertencia) {
        this(id, cultivoId, tipoCultivo, faseCultivo, temperatura, humedadAmbiental,
                humedadSuelo, recomendacion, accionSugerida, fecha, ejecutada, accionRepetida,
                advertencia, ejecutada ? "EJECUTADA" : "PENDIENTE", null);
    }
}
