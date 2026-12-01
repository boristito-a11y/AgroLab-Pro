package com.agrolab.cultivos_service.application.service;

import com.agrolab.cultivos_service.application.port.input.CultivoUseCase;
import com.agrolab.cultivos_service.application.port.output.CultivoRepositoryPort;
import com.agrolab.cultivos_service.domain.exception.ReglaNegocioException;
import com.agrolab.cultivos_service.domain.model.Cultivo;
import com.agrolab.cultivos_service.domain.model.Lectura;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CultivoService implements CultivoUseCase {

    private final CultivoRepositoryPort repository;

    public CultivoService(CultivoRepositoryPort repository) {
        this.repository = repository;
    }

    @Override
    public List<Cultivo> listar(String usuario) {
        if (usuario != null && !usuario.isBlank()) {
            return repository.findByUsuario(usuario);
        }
        return repository.findAll();
    }

    @Override
    public Cultivo obtener(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ReglaNegocioException("Cultivo con ID " + id + " no existe"));
    }

    @Override
    public Cultivo crear(String nombre, String tipo, String fase, String usuario) {
        Cultivo nuevo = new Cultivo(null, nombre, tipo, fase, usuario != null ? usuario : "agricultor");
        return repository.save(nuevo);
    }

    @Override
    public Lectura registrarLectura(Long cultivoId, double temp, double humAmb, double humSuelo) {
        obtener(cultivoId); // valida existencia
        Lectura lectura = Lectura.registrar(cultivoId, temp, humAmb, humSuelo, LocalDateTime.now());
        return repository.saveLectura(lectura);
    }

    @Override
    public List<Lectura> lecturasDeCultivo(Long cultivoId) {
        obtener(cultivoId); // valida existencia
        return repository.findLecturasByCultivoId(cultivoId);
    }
}
