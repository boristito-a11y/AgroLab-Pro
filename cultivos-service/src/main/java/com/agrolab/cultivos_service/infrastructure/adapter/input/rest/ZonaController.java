package com.agrolab.cultivos_service.infrastructure.adapter.input.rest;

import com.agrolab.cultivos_service.application.port.input.ZonaUseCase;
import com.agrolab.cultivos_service.domain.model.Zona;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/zonas")
public class ZonaController {

    private final ZonaUseCase useCase;

    public ZonaController(ZonaUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping
    public List<Zona> listar(@RequestParam(required = false) String usuario) {
        return useCase.listar(usuario);
    }

    @PostMapping
    public ResponseEntity<Zona> crear(@RequestBody ZonaRequest req) {
        Zona z = useCase.crear(req.departamento(), req.provincia(), req.latitud(), req.longitud(), req.usuario());
        return ResponseEntity.ok(z);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Zona> actualizar(@PathVariable Long id, @RequestBody ZonaRequest req) {
        Zona z = useCase.actualizar(id, req.departamento(), req.provincia(), req.latitud(), req.longitud());
        return ResponseEntity.ok(z);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        useCase.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    public record ZonaRequest(String departamento, String provincia, double latitud, double longitud, String usuario) {
        public ZonaRequest(String departamento, String provincia, double latitud, double longitud) {
            this(departamento, provincia, latitud, longitud, "sin_asignar");
        }
    }
}
