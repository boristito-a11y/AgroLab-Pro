package com.agrolab.cultivos_service.domain.model;

public record Cultivo(Long id, String nombre, String tipo, String fase, String usuario) {
    public Cultivo(Long id, String nombre, String tipo, String fase) {
        this(id, nombre, tipo, fase, "sin_asignar");
    }

    public Cultivo {
        if (nombre == null || nombre.isBlank()) throw new IllegalArgumentException("El nombre es obligatorio");
        if (tipo == null || tipo.isBlank()) throw new IllegalArgumentException("El tipo es obligatorio");
        if (fase == null || fase.isBlank()) throw new IllegalArgumentException("La fase es obligatoria");
        if (usuario == null || usuario.isBlank()) usuario = "sin_asignar";
    }
}
