package com.agrolab.cultivos_service.infrastructure.adapter.output.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LecturaJpaRepository extends JpaRepository<LecturaEntity, Long> {
    List<LecturaEntity> findByCultivoId(Long cultivoId);
}