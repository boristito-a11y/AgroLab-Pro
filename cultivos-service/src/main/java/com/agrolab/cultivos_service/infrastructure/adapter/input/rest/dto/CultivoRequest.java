package com.agrolab.cultivos_service.infrastructure.adapter.input.rest.dto;

public record CultivoRequest(String nombre, String tipo, String fase, String usuario) {
    public CultivoRequest(String nombre, String tipo, String fase) {
        this(nombre, tipo, fase, "agricultor");
    }
}
