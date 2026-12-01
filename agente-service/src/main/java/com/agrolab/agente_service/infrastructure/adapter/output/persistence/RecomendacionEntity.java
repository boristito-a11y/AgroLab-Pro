package com.agrolab.agente_service.infrastructure.adapter.output.persistence;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "recomendaciones")
public class RecomendacionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long cultivoId;
    private String tipoCultivo;
    private String faseCultivo;
    private double temperatura;
    private double humedadAmbiental;
    private double humedadSuelo;

    @Column(columnDefinition = "TEXT")
    private String recomendacion;

    private String accionSugerida;

    // Boolean nullable para tolerar tablas creadas antes del control de acciones.
    private Boolean ejecutada;
    private Boolean accionRepetida;

    @Column(columnDefinition = "TEXT")
    private String advertencia;

    private String estado;

    @Column(columnDefinition = "TEXT")
    private String justificacion;

    private LocalDateTime fecha;

    public RecomendacionEntity() {}

    // Getters y Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getCultivoId() { return cultivoId; }
    public void setCultivoId(Long cultivoId) { this.cultivoId = cultivoId; }
    public String getTipoCultivo() { return tipoCultivo; }
    public void setTipoCultivo(String tipoCultivo) { this.tipoCultivo = tipoCultivo; }
    public String getFaseCultivo() { return faseCultivo; }
    public void setFaseCultivo(String faseCultivo) { this.faseCultivo = faseCultivo; }
    public double getTemperatura() { return temperatura; }
    public void setTemperatura(double temperatura) { this.temperatura = temperatura; }
    public double getHumedadAmbiental() { return humedadAmbiental; }
    public void setHumedadAmbiental(double humedadAmbiental) { this.humedadAmbiental = humedadAmbiental; }
    public double getHumedadSuelo() { return humedadSuelo; }
    public void setHumedadSuelo(double humedadSuelo) { this.humedadSuelo = humedadSuelo; }
    public String getRecomendacion() { return recomendacion; }
    public void setRecomendacion(String recomendacion) { this.recomendacion = recomendacion; }
    public String getAccionSugerida() { return accionSugerida; }
    public void setAccionSugerida(String accionSugerida) { this.accionSugerida = accionSugerida; }
    public Boolean getEjecutada() { return ejecutada; }
    public void setEjecutada(Boolean ejecutada) { this.ejecutada = ejecutada; }
    public Boolean getAccionRepetida() { return accionRepetida; }
    public void setAccionRepetida(Boolean accionRepetida) { this.accionRepetida = accionRepetida; }
    public String getAdvertencia() { return advertencia; }
    public void setAdvertencia(String advertencia) { this.advertencia = advertencia; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getJustificacion() { return justificacion; }
    public void setJustificacion(String justificacion) { this.justificacion = justificacion; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
}
