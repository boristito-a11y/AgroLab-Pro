package com.agrolab.agente_service.infrastructure.adapter.input.rest;

import com.agrolab.agente_service.application.port.input.AgenteUseCase;
import com.agrolab.agente_service.domain.exception.AgenteException;
import com.agrolab.agente_service.domain.model.DatosLectura;
import com.agrolab.agente_service.domain.model.Recomendacion;
import com.agrolab.agente_service.infrastructure.adapter.input.rest.dto.RecomendacionRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/agente")
public class AgenteController {

    private final AgenteUseCase useCase;

    public AgenteController(AgenteUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/recomendacion")
    public ResponseEntity<Recomendacion> generar(@RequestBody RecomendacionRequest req) {
        DatosLectura datos = new DatosLectura(
                req.cultivoId(), req.tipoCultivo(), req.faseCultivo(),
                req.temperatura(), req.humedadAmbiental(), req.humedadSuelo(), req.horasDesdeUltimoRiego()
        );
        return ResponseEntity.ok(useCase.generarRecomendacion(datos));
    }

    @GetMapping("/historial")
    public ResponseEntity<List<Recomendacion>> historial(@RequestParam(required = false) String mes) {
        return ResponseEntity.ok(useCase.listarHistorial(mes));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Recomendacion> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(useCase.obtenerRecomendacion(id));
    }

    @PostMapping("/{id}/ejecutar")
    public ResponseEntity<Recomendacion> ejecutar(@PathVariable Long id) {
        return ResponseEntity.ok(useCase.marcarEjecutada(id));
    }

    @PostMapping("/{id}/rechazar")
    public ResponseEntity<Recomendacion> rechazar(@PathVariable Long id,
                                                  @RequestBody RechazoRequest req) {
        return ResponseEntity.ok(useCase.rechazar(id, req.justificacion()));
    }

    /** Una regla de negocio rota se responde como 400 con su mensaje, no como error 500. */
    @ExceptionHandler(AgenteException.class)
    public ResponseEntity<String> reglaNegocio(AgenteException e) {
        return ResponseEntity.badRequest().body(e.getMessage());
    }

    public record RechazoRequest(String justificacion) {}
}
