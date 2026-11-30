package com.umsa.cotizador.app.model;

/** Negocio/puesto de la Feria Uyustus. */
public final class Negocio {
    private final String id;
    private final String nombre;
    private final String descripcion;
    private final double latitud;
    private final double longitud;
    private final String referencia;
    private final String estado;
    private String idUsuario = "";
    private String correoPropietario = "";
    private String creadoEn = "";

    public Negocio(String id, String nombre, String descripcion, double latitud,
                   double longitud, String referencia, String estado) {
        this.id = id;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.latitud = latitud;
        this.longitud = longitud;
        this.referencia = referencia;
        this.estado = estado;
    }

    public String getId() { return id; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public double getLatitud() { return latitud; }
    public double getLongitud() { return longitud; }
    public String getReferencia() { return referencia; }
    public String getEstado() { return estado; }
    public String getIdUsuario() { return idUsuario; }
    public void setIdUsuario(String idUsuario) { this.idUsuario = idUsuario == null ? "" : idUsuario; }
    public String getCorreoPropietario() { return correoPropietario; }
    public void setCorreoPropietario(String correoPropietario) {
        this.correoPropietario = correoPropietario == null ? "" : correoPropietario;
    }
    public String getCreadoEn() { return creadoEn; }
    public void setCreadoEn(String creadoEn) { this.creadoEn = creadoEn == null ? "" : creadoEn; }
}
