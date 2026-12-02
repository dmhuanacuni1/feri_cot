package com.umsa.cotizador.app.model;

/** Categoría del catálogo; el vendedor la elige al publicar. */
public final class Categoria {
    private final String id;
    private final String nombre;

    public Categoria(String id, String nombre) {
        this.id = id;
        this.nombre = nombre;
    }

    public String getId() { return id; }
    public String getNombre() { return nombre; }
}
