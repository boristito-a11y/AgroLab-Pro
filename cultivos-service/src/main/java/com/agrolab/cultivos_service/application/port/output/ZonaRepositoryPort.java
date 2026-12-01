package com.agrolab.cultivos_service.application.port.output;

import com.agrolab.cultivos_service.domain.model.Zona;
import java.util.List;
import java.util.Optional;

public interface ZonaRepositoryPort {
    List<Zona> findAll();
    List<Zona> findByUsuario(String usuario);
    Optional<Zona> findById(Long id);
    Zona save(Zona zona);
    void deleteById(Long id);
}
