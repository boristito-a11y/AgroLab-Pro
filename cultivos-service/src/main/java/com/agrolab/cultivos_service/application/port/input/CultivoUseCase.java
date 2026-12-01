package com.agrolab.cultivos_service.application.port.input;

import com.agrolab.cultivos_service.domain.model.Cultivo;
import com.agrolab.cultivos_service.domain.model.Lectura;
import java.util.List;

public interface CultivoUseCase {
    List<Cultivo> listar(String usuario);
    Cultivo obtener(Long id);
    Cultivo crear(String nombre, String tipo, String fase, String usuario);
    Lectura registrarLectura(Long cultivoId, double temp, double humAmb, double humSuelo);
    List<Lectura> lecturasDeCultivo(Long cultivoId);
}
