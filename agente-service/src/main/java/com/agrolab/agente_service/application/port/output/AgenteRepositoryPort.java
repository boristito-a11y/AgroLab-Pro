package com.agrolab.agente_service.application.port.output;

import com.agrolab.agente_service.domain.model.Recomendacion;
import java.util.List;
import java.util.Optional;

public interface AgenteRepositoryPort {
    Recomendacion save(Recomendacion recomendacion);
    List<Recomendacion> findAll();
    Optional<Recomendacion> findById(Long id);
    Optional<Recomendacion> findUltimaPorCultivo(Long cultivoId);
    Recomendacion marcarEjecutada(Long id);
}
