package com.agrolab.agente_service.application.port.input;

import com.agrolab.agente_service.domain.model.DatosLectura;
import com.agrolab.agente_service.domain.model.Recomendacion;
import java.util.List;

public interface AgenteUseCase {
    Recomendacion generarRecomendacion(DatosLectura datos);
    List<Recomendacion> listarHistorial();
    List<Recomendacion> listarHistorial(String mes);
    Recomendacion obtenerRecomendacion(Long id);
    Recomendacion marcarEjecutada(Long id);
    Recomendacion rechazar(Long id, String justificacion);
    void rechazarPendientesVencidas();
}
