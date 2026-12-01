package com.agrolab.cultivos_service.infrastructure.adapter.input.rest;

import com.agrolab.cultivos_service.application.port.input.UsuarioUseCase;
import com.agrolab.cultivos_service.domain.model.Usuario;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioUseCase useCase;

    public UsuarioController(UsuarioUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping
    public List<Usuario> listar() {
        // Nunca exponemos credenciales en el listado (ni siquiera ya cifradas).
        return useCase.listar().stream().map(UsuarioController::sinPassword).toList();
    }

    @GetMapping("/username/{username}")
    public ResponseEntity<Usuario> buscarPorUsername(@PathVariable String username,
                                                     @RequestParam(defaultValue = "false") boolean credencial) {
        // La credencial (hash) solo se entrega al frontend cuando la pide
        // explícitamente para validar el inicio de sesión.
        return useCase.buscarPorUsername(username)
                .map(u -> credencial ? u : sinPassword(u))
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Usuario> crear(@RequestBody UsuarioRequest req) {
        Usuario u = new Usuario(null, req.nombre(), req.apellido(), req.dni(), req.celular(), req.correo(), req.username(), req.password(), "USER", true);
        return ResponseEntity.ok(sinPassword(useCase.crear(u)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Usuario> actualizar(@PathVariable Long id, @RequestBody UsuarioRequest req) {
        Usuario cambios = new Usuario(id, req.nombre(), req.apellido(), req.dni(), req.celular(), req.correo(), req.username(), req.password(), "USER", true);
        return ResponseEntity.ok(useCase.actualizar(id, cambios));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        useCase.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    public record UsuarioRequest(String nombre, String apellido, String dni, String celular, String correo, String username, String password) {}

    private static Usuario sinPassword(Usuario usuario) {
        return new Usuario(
                usuario.id(), usuario.nombre(), usuario.apellido(), usuario.dni(),
                usuario.celular(), usuario.correo(), usuario.username(), null,
                usuario.rol(), usuario.activo());
    }
}
