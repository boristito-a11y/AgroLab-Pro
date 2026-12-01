package com.agrolab.cultivos_service.infrastructure.adapter.output.persistence;

import com.agrolab.cultivos_service.application.port.output.AlertaRespuestaRepositoryPort;
import com.agrolab.cultivos_service.domain.model.AlertaRespuesta;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class AlertaRespuestaPersistenceAdapter implements AlertaRespuestaRepositoryPort {

    private final AlertaRespuestaJpaRepository repo;

    public AlertaRespuestaPersistenceAdapter(AlertaRespuestaJpaRepository repo) {
        this.repo = repo;
    }

    @Override
    public List<AlertaRespuesta> findAll() {
        return repo.findAll().stream().map(this::toDomain).toList();
    }

    @Override
    public List<AlertaRespuesta> findByUsuario(String usuario) {
        return repo.findByUsuario(usuario).stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<AlertaRespuesta> findByAlertaIdAndUsuario(Long alertaId, String usuario) {
        return repo.findByAlertaIdAndUsuario(alertaId, usuario).map(this::toDomain);
    }

    @Override
    public AlertaRespuesta save(AlertaRespuesta respuesta) {
        AlertaRespuestaEntity entity = new AlertaRespuestaEntity();
        entity.setId(respuesta.id());
        entity.setAlertaId(respuesta.alertaId());
        entity.setUsuario(respuesta.usuario());
        entity.setProvincia(respuesta.provincia());
        entity.setEstado(respuesta.estado());
        entity.setLeida(respuesta.leida());
        entity.setJustificacion(respuesta.justificacion());
        entity.setFechaLimite(respuesta.fechaLimite());
        entity.setFechaRespuesta(respuesta.fechaRespuesta());
        return toDomain(repo.save(entity));
    }

    private AlertaRespuesta toDomain(AlertaRespuestaEntity e) {
        return new AlertaRespuesta(e.getId(), e.getAlertaId(), e.getUsuario(), e.getProvincia(),
                e.getEstado(), e.isLeida(), e.getJustificacion(), e.getFechaLimite(), e.getFechaRespuesta());
    }
}
