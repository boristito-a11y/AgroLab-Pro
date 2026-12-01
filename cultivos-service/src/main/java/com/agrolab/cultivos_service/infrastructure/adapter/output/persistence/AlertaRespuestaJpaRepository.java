package com.agrolab.cultivos_service.infrastructure.adapter.output.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AlertaRespuestaJpaRepository extends JpaRepository<AlertaRespuestaEntity, Long> {
    List<AlertaRespuestaEntity> findByUsuario(String usuario);
    Optional<AlertaRespuestaEntity> findByAlertaIdAndUsuario(Long alertaId, String usuario);
    List<AlertaRespuestaEntity> findByEstado(String estado);
}
