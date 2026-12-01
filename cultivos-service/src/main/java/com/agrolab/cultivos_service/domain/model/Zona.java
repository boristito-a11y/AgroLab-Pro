package com.agrolab.cultivos_service.domain.model;

public record Zona(Long id, String departamento, String provincia, double latitud, double longitud, String usuario) {
    public Zona(Long id, String departamento, String provincia, double latitud, double longitud) {
        this(id, departamento, provincia, latitud, longitud, "sin_asignar");
    }
}
