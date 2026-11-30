package com.umsa.cotizador.app.model;

/** Reporte de un comprador sobre un negocio; el administrador lo revisa. */
public final class Reporte {
    private final String id;
    private final String motivo;
    private final String estado;
    private final String idNegocio;
    private final String nombreNegocio;
    private final String correoUsuario;
    private final String fecha;

    public Reporte(String id, String motivo, String estado, String idNegocio,
                   String nombreNegocio, String correoUsuario, String fecha) {
        this.id = id;
        this.motivo = motivo;
        this.estado = estado;
        this.idNegocio = idNegocio;
        this.nombreNegocio = nombreNegocio;
        this.correoUsuario = correoUsuario;
        this.fecha = fecha;
    }

    public String getId() { return id; }
    public String getMotivo() { return motivo; }
    public String getEstado() { return estado; }
    public String getIdNegocio() { return idNegocio; }
    public String getNombreNegocio() { return nombreNegocio; }
    public String getCorreoUsuario() { return correoUsuario; }
    public String getFecha() { return fecha; }
}
