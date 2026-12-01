package com.agrolab.cultivos_service.infrastructure.adapter.input.rest;

import com.agrolab.cultivos_service.application.port.input.CultivoUseCase;
import com.agrolab.cultivos_service.domain.model.Cultivo;
import com.agrolab.cultivos_service.domain.model.Lectura;
import com.agrolab.cultivos_service.infrastructure.adapter.input.rest.dto.CultivoRequest;
import com.agrolab.cultivos_service.infrastructure.adapter.input.rest.dto.LecturaRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cultivos")
public class CultivoController {

    private final CultivoUseCase useCase;

    public CultivoController(CultivoUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping
    public List<Cultivo> listar(@RequestParam(required = false) String usuario) {
        return useCase.listar(usuario);
    }

    @GetMapping("/{id}")
    public Cultivo obtener(@PathVariable Long id) {
        return useCase.obtener(id);
    }

    @PostMapping
    public ResponseEntity<Cultivo> crear(@RequestBody CultivoRequest req) {
        Cultivo c = useCase.crear(req.nombre(), req.tipo(), req.fase(), req.usuario());
        return ResponseEntity.status(HttpStatus.CREATED).body(c);
    }

    @PostMapping("/{id}/lecturas")
    public ResponseEntity<Lectura> registrarLectura(@PathVariable Long id, @RequestBody LecturaRequest req) {
        Lectura l = useCase.registrarLectura(id, req.temperatura(), req.humedadAmbiental(), req.humedadSuelo());
        return ResponseEntity.status(HttpStatus.CREATED).body(l);
    }

    @GetMapping("/{id}/lecturas")
    public List<Lectura> lecturas(@PathVariable Long id) {
        return useCase.lecturasDeCultivo(id);
    }
}
