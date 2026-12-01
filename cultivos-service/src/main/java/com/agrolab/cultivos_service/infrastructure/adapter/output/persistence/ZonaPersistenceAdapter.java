package com.agrolab.cultivos_service.infrastructure.adapter.output.persistence;

import com.agrolab.cultivos_service.application.port.output.ZonaRepositoryPort;
import com.agrolab.cultivos_service.domain.model.Zona;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Optional;

@Component
public class ZonaPersistenceAdapter implements ZonaRepositoryPort {

    private final ZonaJpaRepository repo;

    public ZonaPersistenceAdapter(ZonaJpaRepository repo) {
        this.repo = repo;
    }

    @Override
    public List<Zona> findAll() {
        return repo.findAll().stream().map(this::toDomain).toList();
    }

    @Override
    public List<Zona> findByUsuario(String usuario) {
        return repo.findByUsuario(usuario).stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<Zona> findById(Long id) {
        return repo.findById(id).map(this::toDomain);
    }

    @Override
    public Zona save(Zona zona) {
        ZonaEntity entity = new ZonaEntity();
        entity.setId(zona.id());
        entity.setDepartamento(zona.departamento());
        entity.setProvincia(zona.provincia());
        entity.setLatitud(zona.latitud());
        entity.setLongitud(zona.longitud());
        entity.setUsuario(zona.usuario() != null ? zona.usuario() : "agricultor");
        return toDomain(repo.save(entity));
    }

    @Override
    public void deleteById(Long id) {
        repo.deleteById(id);
    }

    private Zona toDomain(ZonaEntity e) {
        return new Zona(e.getId(), e.getDepartamento(), e.getProvincia(), e.getLatitud(), e.getLongitud(), e.getUsuario());
    }
}
