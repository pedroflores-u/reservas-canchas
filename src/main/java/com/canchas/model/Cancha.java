package com.canchas.model;

public class Cancha {
    private Integer idCancha;
    private Short idTipoCancha;
    private String nombre;
    private String ubicacion;
    private String estado;
    private String tipoNombre;

    public Integer getIdCancha() { return idCancha; }
    public void setIdCancha(Integer idCancha) { this.idCancha = idCancha; }
    public Short getIdTipoCancha() { return idTipoCancha; }
    public void setIdTipoCancha(Short idTipoCancha) { this.idTipoCancha = idTipoCancha; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getUbicacion() { return ubicacion; }
    public void setUbicacion(String ubicacion) { this.ubicacion = ubicacion; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getTipoNombre() { return tipoNombre; }
    public void setTipoNombre(String tipoNombre) { this.tipoNombre = tipoNombre; }
}
