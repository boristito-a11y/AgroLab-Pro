package com.agrolab.cultivos_service.infrastructure.adapter.output.persistence;

import com.agrolab.cultivos_service.application.port.output.UsuarioRepositoryPort;
import com.agrolab.cultivos_service.domain.model.Usuario;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Optional;

@Component
public class UsuarioPersistenceAdapter implements UsuarioRepositoryPort {

    private final UsuarioJpaRepository repo;

    public UsuarioPersistenceAdapter(UsuarioJpaRepository repo) {
        this.repo = repo;
    }

    @Override
    public List<Usuario> findAll() {
        return repo.findAll().stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<Usuario> findById(Long id) {
        return repo.findById(id).map(this::toDomain);
    }

    @Override
    public Usuario save(Usuario usuario) {
        UsuarioEntity entity = new UsuarioEntity();
        entity.setId(usuario.id());
        entity.setNombre(usuario.nombre());
        entity.setApellido(usuario.apellido());
        entity.setDni(usuario.dni());
        entity.setCelular(usuario.celular());
        entity.setCorreo(usuario.correo());
        entity.setUsername(usuario.username());
        entity.setPassword(usuario.password());
        entity.setRol(usuario.rol());
        entity.setActivo(usuario.activo());
        return toDomain(repo.save(entity));
    }

    @Override
    public void deleteById(Long id) {
        repo.deleteById(id);
    }

    @Override
    public Optional<Usuario> findByUsername(String username) {
        return repo.findByUsername(username).map(this::toDomain);
    }

    private Usuario toDomain(UsuarioEntity e) {
        return new Usuario(e.getId(), e.getNombre(), e.getApellido(), e.getDni(), e.getCelular(), e.getCorreo(), e.getUsername(), e.getPassword(), e.getRol(), e.isActivo());
    }
}