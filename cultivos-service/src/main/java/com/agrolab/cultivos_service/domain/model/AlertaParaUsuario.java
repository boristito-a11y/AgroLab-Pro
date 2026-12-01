package com.agrolab.cultivos_service.domain.model;

import java.time.LocalDateTime;

/**
 * Vista combinada de una alerta con la respuesta del agricultor autenticado.
 */
public record AlertaParaUsuario(Long id, String mensaje, String provincia, String accion,
                                String motivo, LocalDateTime fecha, String estado,
                                boolean leida, String justificacion,
                                LocalDateTime fechaLimite, LocalDateTime fechaRespuesta) {
}
