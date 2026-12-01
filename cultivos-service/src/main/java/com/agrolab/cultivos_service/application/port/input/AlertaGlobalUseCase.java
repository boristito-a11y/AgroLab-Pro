package com.agrolab.cultivos_service.application.port.input;

import com.agrolab.cultivos_service.domain.model.AlertaGlobal;
import com.agrolab.cultivos_service.domain.model.AlertaParaUsuario;

import java.util.List;
import java.util.Map;

public interface AlertaGlobalUseCase {
    List<AlertaGlobal> listar();
    AlertaGlobal crear(String mensaje, String provincia, String accion, String motivo);
    List<AlertaParaUsuario> listarParaUsuario(String usuario);
    void marcarLeidas(String usuario);
    AlertaParaUsuario responder(Long alertaId, String usuario, boolean aceptada, String justificacion);
    Map<String, Object> estadisticas();
    Map<String, Object> estadisticas(String mes);
    List<Map<String, Object>> historialUsuario(String usuario);
    void procesarVencidas();
}
