package com.agrolab.cultivos_service.application.port.input;

import com.agrolab.cultivos_service.domain.model.Usuario;
import java.util.List;
import java.util.Optional;

public interface UsuarioUseCase {
    List<Usuario> listar();
    Usuario crear(Usuario usuario);
    Usuario actualizar(Long id, Usuario usuario);
    void eliminar(Long id);
    Optional<Usuario> buscarPorUsername(String username);
}
