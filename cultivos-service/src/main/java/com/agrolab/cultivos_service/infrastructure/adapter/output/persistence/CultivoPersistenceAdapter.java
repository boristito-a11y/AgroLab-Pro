package com.agrolab.cultivos_service.infrastructure.adapter.output.persistence;

import com.agrolab.cultivos_service.application.port.output.CultivoRepositoryPort;
import com.agrolab.cultivos_service.domain.model.Cultivo;
import com.agrolab.cultivos_service.domain.model.Lectura;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class CultivoPersistenceAdapter implements CultivoRepositoryPort {

    private final CultivoJpaRepository cultivoRepo;
    private final LecturaJpaRepository lecturaRepo;

    public CultivoPersistenceAdapter(CultivoJpaRepository cultivoRepo, LecturaJpaRepository lecturaRepo) {
        this.cultivoRepo = cultivoRepo;
        this.lecturaRepo = lecturaRepo;
    }

    @Override
    public List<Cultivo> findAll() {
        return cultivoRepo.findAll().stream().map(this::toDomain).toList();
    }

    @Override
    public List<Cultivo> findByUsuario(String usuario) {
        return cultivoRepo.findByUsuario(usuario).stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<Cultivo> findById(Long id) {
        return cultivoRepo.findById(id).map(this::toDomain);
    }

    @Override
    public Cultivo save(Cultivo cultivo) {
        CultivoEntity entity = new CultivoEntity();
        if (cultivo.id() != null) {
            entity.setId(cultivo.id());
        }
        entity.setNombre(cultivo.nombre());
        entity.setTipo(cultivo.tipo());
        entity.setFase(cultivo.fase());
        entity.setUsuario(cultivo.usuario() != null ? cultivo.usuario() : "agricultor");
        return toDomain(cultivoRepo.save(entity));
    }

    @Override
    public Lectura saveLectura(Lectura lectura) {
        LecturaEntity entity = new LecturaEntity();
        entity.setCultivoId(lectura.cultivoId());
        entity.setTemperatura(lectura.temperatura());
        entity.setHumedadAmbiental(lectura.humedadAmbiental());
        entity.setHumedadSuelo(lectura.humedadSuelo());
        entity.setFecha(lectura.fecha());
        return toDomain(lecturaRepo.save(entity));
    }

    @Override
    public List<Lectura> findLecturasByCultivoId(Long cultivoId) {
        return lecturaRepo.findByCultivoId(cultivoId).stream().map(this::toDomain).toList();
    }

    private Cultivo toDomain(CultivoEntity e) {
        return new Cultivo(e.getId(), e.getNombre(), e.getTipo(), e.getFase(), e.getUsuario());
    }

    private Lectura toDomain(LecturaEntity e) {
        return new Lectura(e.getId(), e.getCultivoId(), e.getTemperatura(),
                e.getHumedadAmbiental(), e.getHumedadSuelo(), e.getFecha());
    }
}
