package com.agrolab.agente_service.infrastructure.adapter.output.persistence;

import com.agrolab.agente_service.application.port.output.AgenteRepositoryPort;
import com.agrolab.agente_service.domain.model.Recomendacion;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class AgentePersistenceAdapter implements AgenteRepositoryPort {

    private final RecomendacionJpaRepository repo;

    public AgentePersistenceAdapter(RecomendacionJpaRepository repo) {
        this.repo = repo;
    }

    @Override
    public Recomendacion save(Recomendacion r) {
        RecomendacionEntity e = new RecomendacionEntity();
        if (r.id() != null) {
            e.setId(r.id());
        }
        e.setCultivoId(r.cultivoId());
        e.setTipoCultivo(r.tipoCultivo());
        e.setFaseCultivo(r.faseCultivo());
        e.setTemperatura(r.temperatura());
        e.setHumedadAmbiental(r.humedadAmbiental());
        e.setHumedadSuelo(r.humedadSuelo());
        e.setRecomendacion(r.recomendacion());
        e.setAccionSugerida(r.accionSugerida());
        e.setEjecutada(r.ejecutada());
        e.setAccionRepetida(r.accionRepetida());
        e.setAdvertencia(r.advertencia());
        e.setEstado(r.estado());
        e.setJustificacion(r.justificacion());
        e.setFecha(r.fecha());

        RecomendacionEntity guardado = repo.save(e);
        return toDomain(guardado);
    }

    @Override
    public List<Recomendacion> findAll() {
        return repo.findAll(Sort.by(Sort.Direction.DESC, "fecha")).stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<Recomendacion> findById(Long id) {
        return repo.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<Recomendacion> findUltimaPorCultivo(Long cultivoId) {
        return repo.findTopByCultivoIdOrderByFechaDesc(cultivoId).map(this::toDomain);
    }

    @Override
    public Recomendacion marcarEjecutada(Long id) {
        RecomendacionEntity e = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Recomendacion no encontrada"));
        e.setEjecutada(true);
        e.setEstado("EJECUTADA");
        return toDomain(repo.save(e));
    }

    private Recomendacion toDomain(RecomendacionEntity e) {
        String estado = e.getEstado();
        if (estado == null || estado.isBlank()) {
            estado = Boolean.TRUE.equals(e.getEjecutada()) ? "EJECUTADA" : "PENDIENTE";
        }
        return new Recomendacion(
                e.getId(), e.getCultivoId(), e.getTipoCultivo(), e.getFaseCultivo(),
                e.getTemperatura(), e.getHumedadAmbiental(), e.getHumedadSuelo(),
                e.getRecomendacion(), e.getAccionSugerida(), e.getFecha(),
                Boolean.TRUE.equals(e.getEjecutada()),
                Boolean.TRUE.equals(e.getAccionRepetida()),
                e.getAdvertencia(),
                estado,
                e.getJustificacion()
        );
    }
}
