package com.agrolab.agente_service.application.port.output;

import com.agrolab.agente_service.domain.model.DatosLectura;
import com.agrolab.agente_service.domain.model.Recomendacion;

public interface LlmClientPort {
    Recomendacion obtenerRecomendacionDelLlm(DatosLectura datos);
}