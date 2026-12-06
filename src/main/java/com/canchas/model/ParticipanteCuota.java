package com.canchas.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ParticipanteCuota {
    private Long idParticipanteCuota;
    private Long idReserva;
    private String nombreParticipante;
    private boolean esOrganizador;
    private BigDecimal montoCuota;
    private String estadoPago;
    private LocalDateTime fechaPago;
    private String medioPago;
    private String numeroOperacion;

    public Long getIdParticipanteCuota() { return idParticipanteCuota; }
    public void setIdParticipanteCuota(Long idParticipanteCuota) { this.idParticipanteCuota = idParticipanteCuota; }
    public Long getIdReserva() { return idReserva; }
    public void setIdReserva(Long idReserva) { this.idReserva = idReserva; }
    public String getNombreParticipante() { return nombreParticipante; }
    public void setNombreParticipante(String nombreParticipante) { this.nombreParticipante = nombreParticipante; }
    public boolean isEsOrganizador() { return esOrganizador; }
    public void setEsOrganizador(boolean esOrganizador) { this.esOrganizador = esOrganizador; }
    public BigDecimal getMontoCuota() { return montoCuota; }
    public void setMontoCuota(BigDecimal montoCuota) { this.montoCuota = montoCuota; }
    public String getEstadoPago() { return estadoPago; }
    public void setEstadoPago(String estadoPago) { this.estadoPago = estadoPago; }
    public LocalDateTime getFechaPago() { return fechaPago; }
    public void setFechaPago(LocalDateTime fechaPago) { this.fechaPago = fechaPago; }
    public String getMedioPago() { return medioPago; }
    public void setMedioPago(String medioPago) { this.medioPago = medioPago; }
    public String getNumeroOperacion() { return numeroOperacion; }
    public void setNumeroOperacion(String numeroOperacion) { this.numeroOperacion = numeroOperacion; }
}
