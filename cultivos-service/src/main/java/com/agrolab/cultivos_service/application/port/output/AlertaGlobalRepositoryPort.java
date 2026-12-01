package com.agrolab.cultivos_service.application.port.output;

import com.agrolab.cultivos_service.domain.model.AlertaGlobal;
import java.util.List;

public interface AlertaGlobalRepositoryPort {
    List<AlertaGlobal> findAll();
    AlertaGlobal save(AlertaGlobal alerta);
}