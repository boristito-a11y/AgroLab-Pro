package com.agrolab.cultivos_service.infrastructure.adapter.output.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ZonaJpaRepository extends JpaRepository<ZonaEntity, Long> {
    List<ZonaEntity> findByUsuario(String usuario);
}
