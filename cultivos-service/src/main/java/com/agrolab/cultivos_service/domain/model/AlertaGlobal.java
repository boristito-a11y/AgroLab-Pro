package com.agrolab.cultivos_service.domain.model;

import java.time.LocalDateTime;

/**
 * Alerta enviada por el administrador a una provincia de Arequipa.
 *
 * Incluye la accion recomendada (una de las tres acciones fisicas, sin
 * "Esperar") y el motivo por el que se emite, para que el agricultor pueda
 * aceptarla o rechazarla con una justificacion.
 */
public record AlertaGlobal(Long id, String mensaje, String departamento, String provincia,
                           String accion, String motivo, LocalDateTime fecha) {
}
