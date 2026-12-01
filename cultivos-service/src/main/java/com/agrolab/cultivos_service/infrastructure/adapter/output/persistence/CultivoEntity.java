package com.agrolab.cultivos_service.infrastructure.adapter.output.persistence;

import jakarta.persistence.*;

@Entity
@Table(name = "cultivos")
public class CultivoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false)
    private String tipo;

    @Column(nullable = false)
    private String fase;

    @Column(nullable = false)
    private String usuario = "agricultor";

    public CultivoEntity() {}

    // Getters y Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public String getFase() { return fase; }
    public void setFase(String fase) { this.fase = fase; }
    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }
}
