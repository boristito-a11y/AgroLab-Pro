package com.agrolab.cultivos_service.application.port.output;

import com.agrolab.cultivos_service.domain.model.Cultivo;
import com.agrolab.cultivos_service.domain.model.Lectura;

import java.util.List;
import java.util.Optional;

public interface CultivoRepositoryPort {
    List<Cultivo> findAll();
    List<Cultivo> findByUsuario(String usuario);
    Optional<Cultivo> findById(Long id);
    Cultivo save(Cultivo cultivo);
    Lectura saveLectura(Lectura lectura);
    List<Lectura> findLecturasByCultivoId(Long cultivoId);
}
