package com.agrolab.cultivos_service.application.service;

import com.agrolab.cultivos_service.application.port.input.UsuarioUseCase;
import com.agrolab.cultivos_service.application.port.output.UsuarioRepositoryPort;
import com.agrolab.cultivos_service.domain.model.Usuario;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

@Service
public class UsuarioService implements UsuarioUseCase {

    private static final String PREFIJO = "PBKDF2";
    private static final int ITERACIONES = 120_000;
    private static final int LONGITUD_SALT = 16;
    private static final int BITS_HASH = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UsuarioRepositoryPort repository;

    public UsuarioService(UsuarioRepositoryPort repository) {
        this.repository = repository;
    }

    @Override
    public List<Usuario> listar() {
        return repository.findAll();
    }

    @Override
    public Usuario crear(Usuario usuario) {
        String password = usuario.password();
        String guardada = (password == null || password.isBlank() || esHashSeguro(password))
                ? password
                : hash(password);
        return repository.save(copiar(usuario, guardada));
    }

    @Override
    public Usuario actualizar(Long id, Usuario cambios) {
        Usuario actual = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe el agricultor con id " + id));
        Usuario actualizado = new Usuario(
                actual.id(),
                cambios.nombre(),
                cambios.apellido(),
                cambios.dni(),
                cambios.celular(),
                cambios.correo(),
                actual.username(),
                actual.password(),
                actual.rol(),
                actual.activo()
        );
        return repository.save(actualizado);
    }

    @Override
    public void eliminar(Long id) {
        repository.deleteById(id);
    }

    @Override
    public Optional<Usuario> buscarPorUsername(String username) {
        return repository.findByUsername(username);
    }

    /**
     * Migra al arranque las contraseñas que quedaron en texto plano (o con el
     * antiguo prefijo {noop}) al mismo formato PBKDF2 que usa el frontend.
     * Si la base de datos aún no está disponible, se omite y se reintenta en el
     * siguiente arranque.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void migrarContrasenasAntiguas() {
        try {
            for (Usuario usuario : repository.findAll()) {
                String password = usuario.password();
                if (password == null || password.isBlank() || esHashSeguro(password)) {
                    continue;
                }
                String plano = password.startsWith("{noop}") ? password.substring(6) : password;
                repository.save(copiar(usuario, hash(plano)));
            }
        } catch (Exception e) {
            System.err.println("No se pudieron migrar las contraseñas antiguas: " + e.getMessage());
        }
    }

    private static Usuario copiar(Usuario usuario, String password) {
        return new Usuario(
                usuario.id(), usuario.nombre(), usuario.apellido(), usuario.dni(),
                usuario.celular(), usuario.correo(), usuario.username(), password,
                usuario.rol(), usuario.activo());
    }

    private static boolean esHashSeguro(String valor) {
        return valor != null && valor.trim().startsWith(PREFIJO + "$");
    }

    private static String hash(String password) {
        byte[] salt = new byte[LONGITUD_SALT];
        RANDOM.nextBytes(salt);
        byte[] hash = derivar(password, salt);
        return PREFIJO + "$" + ITERACIONES + "$" + b64(salt) + "$" + b64(hash);
    }

    private static byte[] derivar(String password, byte[] salt) {
        try {
            PBEKeySpec especificacion = new PBEKeySpec(
                    password.toCharArray(), salt, ITERACIONES, BITS_HASH);
            byte[] resultado = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(especificacion).getEncoded();
            especificacion.clearPassword();
            return resultado;
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo derivar la contraseña", e);
        }
    }

    private static String b64(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);
    }
}
