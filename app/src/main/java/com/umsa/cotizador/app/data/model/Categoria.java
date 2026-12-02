package com.umsa.cotizador.app.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Categoría de productos del catálogo (R12–R17). */
public final class Categoria {
    @NonNull
    private final String id;
    @NonNull
    private final String nombre;
    @Nullable
    private final String descripcion;

    /** Crea una categoría con su identificador, nombre y descripción opcional. */
    public Categoria(@NonNull String id, @NonNull String nombre, @Nullable String descripcion) {
        this.id = id == null ? "" : id;
        this.nombre = nombre == null ? "" : nombre;
        this.descripcion = descripcion;
    }

    /** UUID de public.categorias. */
    @NonNull
    public String getId() {
        return id;
    }

    /** Nombre único de la categoría. */
    @NonNull
    public String getNombre() {
        return nombre;
    }

    /** Descripción opcional de la categoría. */
    @Nullable
    public String getDescripcion() {
        return descripcion;
    }

    /** Devuelve el nombre para mostrarlo en selectores desplegables. */
    @NonNull
    @Override
    public String toString() {
        return nombre;
    }
}
