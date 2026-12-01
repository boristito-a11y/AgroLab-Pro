package com.agrolab.cultivos_service.domain.model;

import java.time.LocalDateTime;

/**
 * Respuesta de un agricultor a una alerta del administrador.
 *
 * Estados posibles:
 *  - PENDIENTE: el agricultor aun no responde.
 *  - ACEPTADA: el agricultor acepta realizar la accion.
 *  - RECHAZADA: el agricultor cancela y justifica el motivo.
 *  - AUTOMATICA: no respondio en 1 minuto, el sistema la ejecuta solo.
 */
public record AlertaRespuesta(Long id, Long alertaId, String usuario, String provincia,
                              String estado, boolean leida, String justificacion,
                              LocalDateTime fechaLimite, LocalDateTime fechaRespuesta) {
}
