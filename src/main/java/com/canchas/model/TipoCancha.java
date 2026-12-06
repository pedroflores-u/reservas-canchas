package com.canchas.model;

import java.math.BigDecimal;

public class TipoCancha {
    private Short idTipoCancha;
    private String nombre;
    private String descripcion;
    private BigDecimal tarifaHora;
    private Short participantesMin;
    private Short participantesMax;

    public Short getIdTipoCancha() { return idTipoCancha; }
    public void setIdTipoCancha(Short idTipoCancha) { this.idTipoCancha = idTipoCancha; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public BigDecimal getTarifaHora() { return tarifaHora; }
    public void setTarifaHora(BigDecimal tarifaHora) { this.tarifaHora = tarifaHora; }
    public Short getParticipantesMin() { return participantesMin; }
    public void setParticipantesMin(Short participantesMin) { this.participantesMin = participantesMin; }
    public Short getParticipantesMax() { return participantesMax; }
    public void setParticipantesMax(Short participantesMax) { this.participantesMax = participantesMax; }
}
