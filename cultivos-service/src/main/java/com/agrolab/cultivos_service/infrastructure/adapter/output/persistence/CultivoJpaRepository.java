package com.agrolab.cultivos_service.infrastructure.adapter.output.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CultivoJpaRepository extends JpaRepository<CultivoEntity, Long> {
    List<CultivoEntity> findByUsuario(String usuario);
}
