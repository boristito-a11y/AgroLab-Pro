package com.agrolab.cultivos_service.infrastructure.adapter.output.persistence;

import com.agrolab.cultivos_service.application.port.output.AlertaGlobalRepositoryPort;
import com.agrolab.cultivos_service.domain.model.AlertaGlobal;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class AlertaGlobalPersistenceAdapter implements AlertaGlobalRepositoryPort {

    private final AlertaGlobalJpaRepository repo;

    public AlertaGlobalPersistenceAdapter(AlertaGlobalJpaRepository repo) {
        this.repo = repo;
    }

    @Override
    public List<AlertaGlobal> findAll() {
        return repo.findAll(Sort.by(Sort.Direction.DESC, "fecha")).stream().map(this::toDomain).toList();
    }

    @Override
    public AlertaGlobal save(AlertaGlobal alerta) {
        AlertaGlobalEntity entity = new AlertaGlobalEntity();
        entity.setId(alerta.id());
        entity.setMensaje(alerta.mensaje());
        entity.setDepartamento(alerta.departamento());
        entity.setProvincia(alerta.provincia());
        entity.setAccion(alerta.accion());
        entity.setMotivo(alerta.motivo());
        entity.setFecha(alerta.fecha());
        return toDomain(repo.save(entity));
    }

    private AlertaGlobal toDomain(AlertaGlobalEntity e) {
        return new AlertaGlobal(e.getId(), e.getMensaje(), e.getDepartamento(), e.getProvincia(),
                e.getAccion(), e.getMotivo(), e.getFecha());
    }
}
