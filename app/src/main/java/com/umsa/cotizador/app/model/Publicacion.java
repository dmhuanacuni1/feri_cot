package com.umsa.cotizador.app.model;

/** Publicación activa: producto + negocio + precio (equivalente a la tabla publicaciones). */
public final class Publicacion {
    private final String id;
    private final String idProducto;
    private final String nombreProducto;
    private final String categoria;
    private final String descripcionProducto;
    private final String idNegocio;
    private final String nombreNegocio;
    private final String descripcionNegocio;
    private final double latitud;
    private final double longitud;
    private final String referencia;
    private final double precio;
    private final int stock;
    private boolean masBarata;

    public Publicacion(String id, String idProducto, String nombreProducto, String categoria,
                       String descripcionProducto, String idNegocio, String nombreNegocio,
                       String descripcionNegocio, double latitud, double longitud,
                       String referencia, double precio, int stock) {
        this.id = id;
        this.idProducto = idProducto;
        this.nombreProducto = nombreProducto;
        this.categoria = categoria;
        this.descripcionProducto = descripcionProducto;
        this.idNegocio = idNegocio;
        this.nombreNegocio = nombreNegocio;
        this.descripcionNegocio = descripcionNegocio;
        this.latitud = latitud;
        this.longitud = longitud;
        this.referencia = referencia;
        this.precio = precio;
        this.stock = stock;
    }

    public String getId() { return id; }
    public String getIdProducto() { return idProducto; }
    public String getNombreProducto() { return nombreProducto; }
    public String getCategoria() { return categoria; }
    public String getDescripcionProducto() { return descripcionProducto; }
    public String getIdNegocio() { return idNegocio; }
    public String getNombreNegocio() { return nombreNegocio; }
    public String getDescripcionNegocio() { return descripcionNegocio; }
    public double getLatitud() { return latitud; }
    public double getLongitud() { return longitud; }
    public String getReferencia() { return referencia; }
    public double getPrecio() { return precio; }
    public int getStock() { return stock; }
    public boolean isMasBarata() { return masBarata; }
    public void setMasBarata(boolean masBarata) { this.masBarata = masBarata; }
}
