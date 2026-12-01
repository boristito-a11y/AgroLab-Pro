package com.agrolab.agente_service.infrastructure.adapter.output.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RecomendacionJpaRepository extends JpaRepository<RecomendacionEntity, Long> {
    Optional<RecomendacionEntity> findTopByCultivoIdOrderByFechaDesc(Long cultivoId);
}
