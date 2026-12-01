package com.agrolab.cultivos_service.application.service;

import com.agrolab.cultivos_service.application.port.input.ZonaUseCase;
import com.agrolab.cultivos_service.application.port.output.ZonaRepositoryPort;
import com.agrolab.cultivos_service.domain.model.Zona;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class ZonaService implements ZonaUseCase {

    private final ZonaRepositoryPort repository;

    public ZonaService(ZonaRepositoryPort repository) {
        this.repository = repository;
    }

    @Override
    public List<Zona> listar(String usuario) {
        if (usuario != null && !usuario.isBlank()) {
            return repository.findByUsuario(usuario);
        }
        return repository.findAll();
    }

    @Override
    public Zona crear(String departamento, String provincia, double latitud, double longitud, String usuario) {
        Zona nueva = new Zona(null, departamento, provincia, latitud, longitud, usuario != null ? usuario : "agricultor");
        return repository.save(nueva);
    }

    @Override
    public Zona actualizar(Long id, String departamento, String provincia, double latitud, double longitud) {
        Zona existente = repository.findById(id).orElseThrow(() -> new RuntimeException("Zona no encontrada"));
        Zona actualizada = new Zona(id, departamento, provincia, latitud, longitud, existente.usuario());
        return repository.save(actualizada);
    }

    @Override
    public void eliminar(Long id) {
        repository.deleteById(id);
    }
}
