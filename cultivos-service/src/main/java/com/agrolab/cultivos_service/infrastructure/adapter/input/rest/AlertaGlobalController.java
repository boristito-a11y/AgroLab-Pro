package com.agrolab.cultivos_service.infrastructure.adapter.input.rest;

import com.agrolab.cultivos_service.application.port.input.AlertaGlobalUseCase;
import com.agrolab.cultivos_service.domain.model.AlertaGlobal;
import com.agrolab.cultivos_service.domain.model.AlertaParaUsuario;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/alertas")
public class AlertaGlobalController {

    private final AlertaGlobalUseCase useCase;

    public AlertaGlobalController(AlertaGlobalUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping
    public List<AlertaGlobal> listar() {
        return useCase.listar();
    }

    @PostMapping
    public AlertaGlobal crear(@RequestBody AlertaRequest req) {
        return useCase.crear(req.mensaje(), req.provincia(), req.accion(), req.motivo());
    }

    @GetMapping("/estadisticas")
    public Map<String, Object> estadisticas(@RequestParam(required = false) String mes) {
        return useCase.estadisticas(mes);
    }

    @GetMapping("/usuario/{usuario}")
    public List<AlertaParaUsuario> listarParaUsuario(@PathVariable String usuario) {
        return useCase.listarParaUsuario(usuario);
    }

    @GetMapping("/usuario/{usuario}/pendientes")
    public Map<String, Object> pendientes(@PathVariable String usuario) {
        long total = useCase.listarParaUsuario(usuario).stream()
                .filter(a -> "PENDIENTE".equals(a.estado()))
                .count();
        return Map.of("pendientes", total);
    }

    @GetMapping("/usuario/{usuario}/historial")
    public List<Map<String, Object>> historialUsuario(@PathVariable String usuario) {
        return useCase.historialUsuario(usuario);
    }

    @PostMapping("/usuario/{usuario}/leidas")
    public void marcarLeidas(@PathVariable String usuario) {
        useCase.marcarLeidas(usuario);
    }

    @PostMapping("/{id}/responder")
    public AlertaParaUsuario responder(@PathVariable Long id, @RequestBody ResponderRequest req) {
        return useCase.responder(id, req.usuario(), req.aceptada(), req.justificacion());
    }

    public record AlertaRequest(String mensaje, String provincia, String accion, String motivo) {}

    public record ResponderRequest(String usuario, boolean aceptada, String justificacion) {}
}
