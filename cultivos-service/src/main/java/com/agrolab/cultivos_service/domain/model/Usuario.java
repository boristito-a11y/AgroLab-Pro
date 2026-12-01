package com.agrolab.cultivos_service.domain.model;

public record Usuario(Long id, String nombre, String apellido, String dni, String celular, String correo, String username, String password, String rol, boolean activo) {
}