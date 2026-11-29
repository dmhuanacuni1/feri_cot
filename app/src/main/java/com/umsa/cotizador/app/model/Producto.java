package com.umsa.cotizador.app.model;

/** Catálogo maestro de productos (un producto puede tener muchas publicaciones). */
public final class Producto {
    private final String id;
    private final String nombre;
    private final String categoria;
    private final String descripcion;
    private final String imagenUrl;

    public Producto(String id, String nombre, String categoria, String descripcion, String imagenUrl) {
        this.id = id;
        this.nombre = nombre;
        this.categoria = categoria;
        this.descripcion = descripcion;
        this.imagenUrl = imagenUrl;
    }

    public String getId() { return id; }
    public String getNombre() { return nombre; }
    public String getCategoria() { return categoria; }
    public String getDescripcion() { return descripcion; }
    public String getImagenUrl() { return imagenUrl; }
}
