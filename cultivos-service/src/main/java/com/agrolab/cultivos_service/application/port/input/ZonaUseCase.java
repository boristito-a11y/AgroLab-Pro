package com.agrolab.cultivos_service.application.port.input;

import com.agrolab.cultivos_service.domain.model.Zona;
import java.util.List;

public interface ZonaUseCase {
    List<Zona> listar(String usuario);
    Zona crear(String departamento, String provincia, double latitud, double longitud, String usuario);
    Zona actualizar(Long id, String departamento, String provincia, double latitud, double longitud);
    void eliminar(Long id);
}
