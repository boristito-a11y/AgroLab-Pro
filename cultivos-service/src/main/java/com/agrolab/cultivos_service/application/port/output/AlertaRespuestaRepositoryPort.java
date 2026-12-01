package com.agrolab.cultivos_service.application.port.output;

import com.agrolab.cultivos_service.domain.model.AlertaRespuesta;

import java.util.List;
import java.util.Optional;

public interface AlertaRespuestaRepositoryPort {
    List<AlertaRespuesta> findAll();
    List<AlertaRespuesta> findByUsuario(String usuario);
    Optional<AlertaRespuesta> findByAlertaIdAndUsuario(Long alertaId, String usuario);
    AlertaRespuesta save(AlertaRespuesta respuesta);
}
