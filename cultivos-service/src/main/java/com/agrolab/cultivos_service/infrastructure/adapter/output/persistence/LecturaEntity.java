package com.agrolab.cultivos_service.infrastructure.adapter.output.persistence;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "lecturas")
public class LecturaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long cultivoId;

    @Column(nullable = false)
    private double temperatura;

    @Column(nullable = false)
    private double humedadAmbiental;

    @Column(nullable = false)
    private double humedadSuelo;

    @Column(nullable = false)
    private LocalDateTime fecha;

    public LecturaEntity() {}

    // Getters y Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getCultivoId() { return cultivoId; }
    public void setCultivoId(Long cultivoId) { this.cultivoId = cultivoId; }
    public double getTemperatura() { return temperatura; }
    public void setTemperatura(double temperatura) { this.temperatura = temperatura; }
    public double getHumedadAmbiental() { return humedadAmbiental; }
    public void setHumedadAmbiental(double humedadAmbiental) { this.humedadAmbiental = humedadAmbiental; }
    public double getHumedadSuelo() { return humedadSuelo; }
    public void setHumedadSuelo(double humedadSuelo) { this.humedadSuelo = humedadSuelo; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
}